package app.snackable

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.loadRecipes
import app.snackable.data.saveRecipes
import app.snackable.extract.NeedsManualText
import app.snackable.extract.canonicalVideoKey
import app.snackable.extract.detectPlatform
import app.snackable.extract.fetchSource
import app.snackable.extract.recipeFrom
import app.snackable.extract.resolveVideoKey
import app.snackable.ui.downloadThumb
import app.snackable.ui.thumbFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Sprint 7 "Sofort speichern": what a save without preview says. One place for the toast texts (DESIGN may still change them). */
object QuickSaveTexts {
    const val SAVED = "In Snackable gespeichert"
    const val ALREADY_SAVED = "Schon gespeichert"
    const val NOT_A_VIDEO = "Öffne zuerst ein Video"
    /** Share sheet with text that holds no supported video link (nothing is saved). */
    const val SHARED_NOT_A_VIDEO = "Kein Video von TikTok, Instagram oder YouTube"
    const val FAILED = "Speichern fehlgeschlagen – ist der Speicher voll?"
}

enum class QuickSaveResult(val text: String) {
    SAVED(QuickSaveTexts.SAVED), ALREADY_SAVED(QuickSaveTexts.ALREADY_SAVED), NOT_A_VIDEO(QuickSaveTexts.NOT_A_VIDEO),
    /** The entry could not be written (storage full); nothing was kept. */
    FAILED(QuickSaveTexts.FAILED),
}

/** What the background load found: the canonical video key (resolved short links) and the recipe, null if the source was unreachable. */
class Loaded(val key: String?, val recipe: Recipe?)

/** A load interrupted by process death counts as an attempt; after this many the entry gives up and becomes "Ohne Rezept". */
const val MAX_LOAD_ATTEMPTS = 2

fun placeholderTitle(platform: Platform) = "${platform.label}-Video"

/** The recipe's video key: stored, or derived from the link for recipes saved before Sprint 7. */
fun Recipe.canonicalKey() = videoKey ?: canonicalVideoKey(sourceUrl)

/**
 * The recipe file and everything that must keep working without an activity: quick saves from the Custom Tab button or the
 * share sheet, and the background load that follows. One instance per process (see [SnackableApp]); the ViewModel only
 * reads [recipes] and mutates through here, so there is exactly one in-memory list and one writer.
 *
 * All changes happen under [lock] (memory), the file always gets the latest list ([writeLatest]), so concurrent writers
 * never leave an older snapshot behind.
 */
class RecipeStore(
    private val app: Application,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val file = File(app.filesDir, "recipes.json")
    private val lock = Any()
    private val fileLock = Any()
    private val _recipes = MutableStateFlow<List<Recipe>?>(null) // null = not read yet
    val recipes: StateFlow<List<Recipe>?> = _recipes

    /** Replaceable for tests; the real one fetches like "Rezept hinzufügen". */
    var loader: suspend (String) -> Loaded = { realLoad(app, it) }
    /** Message from the background (a short link turned out to be saved already). */
    var notify: (String) -> Unit = { text -> Handler(Looper.getMainLooper()).post { Toast.makeText(app, text, Toast.LENGTH_SHORT).show() } }

    private val inFlight = mutableSetOf<Long>() // ids being loaded by this process; guarded by lock
    private var resumed = false // guarded by lock

    /** Reads the file once (blocking, small); a file we cannot parse is parked, never overwritten. */
    fun ensureLoaded(): List<Recipe> = synchronized(lock) {
        _recipes.value ?: run {
            try {
                loadRecipes(file)
            } catch (_: Exception) {
                file.renameTo(File(file.path + ".broken-" + System.currentTimeMillis()))
                emptyList()
            }
        }.also { _recipes.value = it }
    }

    /** Tests only: forget the in-memory list so the next use reads the file again (tests write the file directly). */
    fun reloadFromFile() = synchronized(lock) { _recipes.value = null; resumed = false }

    private fun writeLatest() = synchronized(fileLock) { saveRecipes(file, _recipes.value.orEmpty()) }

    /** Changes the list now (UI sees it at once) and writes it; false if the write failed. */
    suspend fun mutate(transform: (List<Recipe>) -> List<Recipe>): Boolean = write { synchronized(lock) { _recipes.value = transform(ensureLoaded()) } }

    /** Adds [recipe] as the newest entry under a fresh id (assigned under the lock, so a quick save cannot collide). */
    suspend fun add(recipe: Recipe): Long {
        var id = 0L
        write { synchronized(lock) { val list = ensureLoaded(); id = nextId(list); _recipes.value = listOf(recipe.copy(id = id)) + list } }
        return id
    }

    private suspend fun write(change: () -> Unit): Boolean {
        change()
        return try { withContext(Dispatchers.IO) { writeLatest() }; true } catch (_: Exception) { false }
    }

    /**
     * Highest id handed out in this process. An id is never reused while a load may still be running for it: otherwise
     * deleting a loading entry and saving the next one would give the next one the old id, and the old load would land
     * in it (TEST Sprint 7). Loads die with the process, so the mark need not survive it. Guarded by [lock].
     */
    private var issued = 0L

    private fun nextId(list: List<Recipe>): Long {
        issued = maxOf((list.maxOfOrNull { it.id } ?: 0) + 1, issued + 1)
        return issued
    }

    // ---------- Sofort speichern ----------

    /**
     * Saves [rawUrl] at once and for good (blocking, one small file write, no network): a placeholder entry "{Plattform}-Video"
     * with the link, `pending = true`. The recipe is loaded afterwards in this process ([startLoad]).
     *
     * Dedupe: the same canonical video key (also for old recipes without a stored key) → [QuickSaveResult.ALREADY_SAVED], nothing
     * added. A short link has no key before its redirect is resolved, so it is saved first (the link must never get lost)
     * and the load resolves it: if that video is already in the library the new entry is removed again and [notify] says
     * "Schon gespeichert". Offline, a short link to an existing video therefore stays as a second entry.
     */
    fun quickSave(rawUrl: String): QuickSaveResult {
        val url = rawUrl.trim()
        val platform = detectPlatform(url) ?: return QuickSaveResult.NOT_A_VIDEO
        resumePending()
        val key = canonicalVideoKey(url)
        val id: Long
        synchronized(lock) {
            val list = ensureLoaded()
            // Any state counts, also entries that are still loading (quick double tap); the same link also covers keyless short links.
            if (list.any { it.sourceUrl == url || key != null && it.canonicalKey() == key }) return QuickSaveResult.ALREADY_SAVED
            id = nextId(list)
            val entry = Recipe(
                id = id, title = placeholderTitle(platform), servings = null, totalMinutes = null, ingredients = emptyList(), steps = emptyList(),
                tags = emptyList(), sourceUrl = url, platform = platform, thumbnailUrl = null, rawText = "",
                createdAt = System.currentTimeMillis(), videoKey = key, pending = true, loadAttempts = 1,
            )
            _recipes.value = listOf(entry) + list
            inFlight += id
        }
        try {
            writeLatest()
        } catch (_: Exception) {
            synchronized(lock) { _recipes.value = _recipes.value.orEmpty().filterNot { it.id == id }; inFlight -= id }
            return QuickSaveResult.FAILED
        }
        startLoad(id, url)
        return QuickSaveResult.SAVED
    }

    private fun startLoad(id: Long, url: String) {
        scope.launch {
            try {
                val loaded = try {
                    loader(url)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Loaded(null, null) // unreachable, private, no WebView …: the entry becomes "Ohne Rezept"
                }
                finish(id, loaded)
            } finally {
                synchronized(lock) { inFlight -= id }
            }
        }
    }

    private fun finish(id: Long, loaded: Loaded) {
        val duplicate = synchronized(lock) {
            val list = _recipes.value.orEmpty()
            val current = list.firstOrNull { it.id == id } ?: return // deleted meanwhile
            val key = loaded.key ?: current.videoKey
            if (key != null && list.any { it.id != id && it.canonicalKey() == key }) {
                _recipes.value = list - current
                true
            } else {
                _recipes.value = list.map { if (it.id == id) settle(current, loaded.recipe, key) else it }
                false
            }
        }
        val _ = runCatching { writeLatest() }
        if (duplicate) notify(QuickSaveTexts.ALREADY_SAVED)
        else loaded.recipe?.thumbnailUrl?.let { val _ = runCatching { downloadThumb(it, thumbFile(app.filesDir, id)) } }
    }

    /**
     * The loaded recipe moves into the placeholder, but only where the user has not put something there meanwhile
     * (pasted text, an edited title): lists and numbers only if empty, the title only while it is the placeholder.
     * Never invents anything: without a [loaded] recipe only `pending` ends.
     */
    private fun settle(current: Recipe, loaded: Recipe?, key: String?): Recipe {
        val done = current.copy(pending = false, loadAttempts = 0, videoKey = key)
        if (loaded == null) return done
        return done.copy(
            title = if (current.title == placeholderTitle(current.platform)) loaded.title.ifBlank { current.title } else current.title,
            servings = current.servings ?: loaded.servings,
            totalMinutes = current.totalMinutes ?: loaded.totalMinutes,
            ingredients = current.ingredients.ifEmpty { loaded.ingredients },
            steps = current.steps.ifEmpty { loaded.steps },
            tags = current.tags.ifEmpty { loaded.tags },
            thumbnailUrl = current.thumbnailUrl ?: loaded.thumbnailUrl,
            websiteUrl = current.websiteUrl ?: loaded.websiteUrl,
            rawText = when {
                current.rawText.isBlank() -> loaded.rawText
                current.rawText.contains(loaded.rawText) -> current.rawText
                else -> loaded.rawText + "\n\n" + current.rawText
            },
        )
    }

    /**
     * Once per process (first use of the store): every entry still `pending` was cut off by a process death. Each gets
     * its load again, unless it already had [MAX_LOAD_ATTEMPTS] tries; then it becomes "Ohne Rezept" instead of pending forever.
     * (A load that finishes normally, even with an error or offline, always ends `pending`; only a killed process leaves it behind.)
     */
    fun resumePending() {
        val retry = synchronized(lock) {
            if (resumed) return
            resumed = true
            val list = ensureLoaded()
            val pending = list.filter { it.pending && it.id !in inFlight }
            if (pending.isEmpty()) return
            val (retry, giveUp) = pending.partition { it.loadAttempts < MAX_LOAD_ATTEMPTS }
            _recipes.value = list.map { r ->
                when {
                    giveUp.any { it.id == r.id } -> r.copy(pending = false)
                    retry.any { it.id == r.id } -> r.copy(loadAttempts = r.loadAttempts + 1)
                    else -> r
                }
            }
            inFlight += retry.map { it.id }
            retry
        }
        val _ = runCatching { writeLatest() }
        retry.forEach { startLoad(it.id, it.sourceUrl) }
    }
}

/** Same extraction as "Rezept hinzufügen" (incl. Instagram's invisible WebView, which needs no activity), without any UI. */
private suspend fun realLoad(app: Application, url: String): Loaded {
    val key = withContext(Dispatchers.IO) { resolveVideoKey(url) }
    val source = try {
        withContext(Dispatchers.IO) { fetchSource(url) }
    } catch (_: NeedsManualText) {
        instagramViaBrowser(app, url)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    return Loaded(key, source?.let { withContext(Dispatchers.IO) { recipeFrom(it) } })
}
