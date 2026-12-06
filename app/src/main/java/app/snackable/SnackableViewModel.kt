package app.snackable

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.Source
import app.snackable.data.loadRecipes
import app.snackable.data.saveRecipes
import app.snackable.extract.NeedsManualText
import app.snackable.extract.detectPlatform
import app.snackable.extract.fetchSource
import app.snackable.extract.recipeFrom
import app.snackable.extract.instagramOpenUrl
import app.snackable.extract.instagramSource
import app.snackable.ui.downloadThumb
import app.snackable.ui.previewThumbFile
import app.snackable.ui.saveThumb
import app.snackable.ui.clearPhotoScratch
import app.snackable.ui.thumbChanged
import app.snackable.ui.thumbFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException

sealed interface Screen {
    data object Library : Screen
    data object Add : Screen
    data class Detail(val id: Long) : Screen
    data class Cook(val id: Long) : Screen
    /** id == null edits the unsaved draft from the Add screen. */
    data class Edit(val id: Long?) : Screen
}

sealed interface AddState {
    data object Input : AddState
    /** 0 = Link öffnen, 1 = Beschreibung lesen, 2 = Rezept erkennen. */
    data class Loading(val step: Int) : AddState
    data class Result(val recipe: Recipe, val note: String?) : AddState
    data class Failed(val title: String, val message: String, val url: String, val prefill: String, val draft: Recipe?) : AddState
    data class Manual(val url: String, val hint: String?, val prefill: String) : AddState
}

class SnackableViewModel(app: Application) : AndroidViewModel(app) {
    private val file = File(app.filesDir, "recipes.json")
    private val filesDir = app.filesDir
    /** A photo picked in Edit waits here until "Speichern" (a discarded edit leaves the recipe's photo alone). */
    val pendingPhoto = File(app.cacheDir, "pending.webp")
    private val writeLock = Mutex() // fair lock: file writes happen in call order

    private val _recipes = MutableStateFlow<List<Recipe>?>(null) // null = still loading
    val recipes: StateFlow<List<Recipe>?> = _recipes

    var stack by mutableStateOf(listOf<Screen>(Screen.Library))
        private set
    var snackbar by mutableStateOf<String?>(null)

    var addUrl by mutableStateOf("")
    var addState by mutableStateOf<AddState>(AddState.Input)
        private set
    private var addJob: Job? = null

    private val loadJob = viewModelScope.launch {
        val list = withContext(Dispatchers.IO) {
            clearPhotoScratch(app.cacheDir) // nothing in there survives a restart anyway (all of it is screen state)
            app.deleteSharedPreferences("settings") // API key from the AI-era builds: no longer used, do not keep a secret around
            try {
                loadRecipes(file)
            } catch (_: Exception) {
                // Never overwrite a file we could not read: park it so the next save does not destroy it.
                file.renameTo(File(file.path + ".broken-" + System.currentTimeMillis()))
                emptyList()
            }
        }
        _recipes.value = list
    }

    // ---------- navigation ----------

    fun open(screen: Screen) { stack = stack + screen }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }

    // ---------- persistence ----------

    private suspend fun mutate(transform: (List<Recipe>) -> List<Recipe>) {
        loadJob.join()
        val next = transform(_recipes.value.orEmpty())
        _recipes.value = next
        try {
            writeLock.withLock { withContext(Dispatchers.IO) { saveRecipes(file, next) } }
        } catch (_: Exception) {
            snackbar = "Speichern fehlgeschlagen – ist der Speicher voll?"
        }
    }

    private fun update(transform: (List<Recipe>) -> List<Recipe>) {
        viewModelScope.launch { mutate(transform) }
    }

    /** Saves a new recipe and shows it. The thumbnail is stored once now, so it survives expiring CDN links. */
    fun saveNew(recipe: Recipe, edit: Boolean = false, photoPicked: Boolean = false) {
        viewModelScope.launch {
            loadJob.join()
            val id = (_recipes.value.orEmpty().maxOfOrNull { it.id } ?: 0) + 1
            mutate { listOf(recipe.copy(id = id, createdAt = System.currentTimeMillis())) + it }
            launch(Dispatchers.IO) {
                val target = thumbFile(filesDir, id)
                val preview = recipe.thumbnailUrl?.let { previewThumbFile(getApplication<Application>().cacheDir, it) }
                when {
                    photoPicked -> usePendingPhoto(target)
                    preview?.exists() == true -> preview.renameTo(target).also { thumbChanged(target) }
                    recipe.thumbnailUrl != null -> { val _ = runCatching { downloadThumb(recipe.thumbnailUrl, target) } } // else lazily on first display
                }
            }
            stack = listOf(Screen.Library, Screen.Detail(id)) + if (edit) listOf(Screen.Edit(id)) else emptyList()
            addState = AddState.Input
            addUrl = ""
            snackbar = "Rezept gespeichert"
        }
    }

    fun saveEdited(recipe: Recipe, photoPicked: Boolean = false) {
        if (photoPicked) viewModelScope.launch(Dispatchers.IO) { usePendingPhoto(thumbFile(filesDir, recipe.id)) }
        update { list -> list.map { if (it.id == recipe.id) recipe else it } }
    }

    private fun usePendingPhoto(target: File) {
        target.parentFile!!.mkdirs()
        if (pendingPhoto.renameTo(target)) thumbChanged(target)
    }

    /** Edit → "Foto ändern": copy and downscale the picked image; false if it could not be read. */
    suspend fun pickPhoto(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            saveThumb(bytes, pendingPhoto)
        }.getOrDefault(false)
    }

    /** End of cooking: the user's own photo becomes the recipe's picture right away (no edit to confirm). */
    suspend fun setOwnPhoto(id: Long, uri: Uri): Boolean {
        if (!pickPhoto(uri)) return false
        withContext(Dispatchers.IO) { usePendingPhoto(thumbFile(filesDir, id)) }
        return true
    }

    fun toggleFavorite(id: Long) = update { list -> list.map { if (it.id == id) it.copy(favorite = !it.favorite) else it } }
    fun delete(id: Long) {
        stack = stack.filterNot { it is Screen.Detail && it.id == id || it is Screen.Cook && it.id == id }
        update { list -> list.filterNot { it.id == id } }
        viewModelScope.launch(Dispatchers.IO) { thumbFile(filesDir, id).let { it.delete(); File(it.path.removeSuffix(".webp") + ".jpg").delete() } }
    }

    // ---------- add flow ----------

    /** From the share sheet: open Add with the link and start right away. */
    fun shared(url: String) {
        addUrl = url
        stack = listOf(Screen.Library, Screen.Add)
        startAdd(url)
    }

    /** "Rezept hinzufügen" starts fresh: an empty link field, unless a load is still running in the background. */
    fun openAdd() {
        if (addState !is AddState.Loading) {
            addState = AddState.Input
            addUrl = ""
        }
        open(Screen.Add)
    }

    fun closeAdd() {
        cancelAdd()
        back()
    }

    fun cancelAdd() {
        addJob?.cancel()
        addState = AddState.Input
    }

    fun startAdd(url: String) = launchAdd {
        addState = AddState.Loading(0)
        try {
            val source = withContext(Dispatchers.IO) { fetchSource(url) }
            addState = AddState.Loading(1)
            extract(source)
        } catch (_: NeedsManualText) {
            val viaBrowser = instagramViaBrowser(url)
            if (viaBrowser != null) extract(viaBrowser) else addState = AddState.Manual(url, "Instagram hat die Beschreibung nicht herausgegeben. Öffne den Beitrag, kopiere die Beschreibung und füge sie hier ein.", "")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            addState = if (e is UnknownHostException || e is ConnectException || e is NoRouteToHostException) {
                AddState.Failed("Keine Internetverbindung.", "Verbinde dich und versuche es erneut.", url, "", null)
            } else {
                AddState.Failed(
                    "Das Video konnte nicht geladen werden.",
                    "Es ist vielleicht privat oder gelöscht. Prüfe den Link oder füge die Beschreibung selbst ein.",
                    url, "", null,
                )
            }
        }
    }

    /** Instagram: plain requests only get the login wall; a real (invisible) browser still gets the caption. */
    private suspend fun instagramViaBrowser(url: String): Source? = try {
        browserMeta(getApplication(), instagramOpenUrl(url))?.let { instagramSource(it.first, it.second, url) }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null // no WebView on this device, or still no caption: the manual way stays
    }

    fun manualOpen(url: String, prefill: String) { addState = AddState.Manual(url, null, prefill) }

    fun manualSubmit(url: String, text: String) = launchAdd {
        val first = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim()
        val platform = detectPlatform(url) ?: Platform.YOUTUBE
        extract(Source(platform, url, first, text, null, null, null))
    }

    private fun launchAdd(block: suspend () -> Unit) {
        addJob?.cancel()
        addJob = viewModelScope.launch { block() }
    }

    private suspend fun extract(source: Source) {
        addState = AddState.Loading(2)
        val recipe = withContext(Dispatchers.IO) { recipeFrom(source) }
        val note = recipe.websiteUrl?.let { "Zutaten und Schritte von ${java.net.URI(it).host?.removePrefix("www.")} – so wie dort veröffentlicht." }
        addState = if (recipe.ingredients.isEmpty() && recipe.steps.isEmpty()) {
            AddState.Failed(
                "In der Beschreibung steht kein Rezept.",
                "Manchmal steht es nur im Video oder in einem Kommentar. Kopiere den Text und füge ihn hier ein.",
                source.url, source.description, recipe,
            )
        } else {
            AddState.Result(recipe, note)
        }
    }

}
