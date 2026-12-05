package app.snackable

import android.app.Application
import android.content.Context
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
import app.snackable.extract.HttpException
import app.snackable.extract.NeedsManualText
import app.snackable.extract.detectPlatform
import app.snackable.extract.extractWithClaude
import app.snackable.extract.fetchSource
import app.snackable.extract.parseRecipe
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
    data object Settings : Screen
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
    // shortcut: Key liegt unverschlüsselt im App-Sandbox, upgrade auf Keystore falls Root-/Backup-Schutz gefordert
    private val prefs by lazy { app.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private val writeLock = Mutex() // fair lock: file writes happen in call order

    private val _recipes = MutableStateFlow<List<Recipe>?>(null) // null = still loading
    val recipes: StateFlow<List<Recipe>?> = _recipes

    var apiKey by mutableStateOf<String?>(null)
        private set
    var keyRejected by mutableStateOf(false)
        private set

    var stack by mutableStateOf(listOf<Screen>(Screen.Library))
        private set
    var snackbar by mutableStateOf<String?>(null)

    var addUrl by mutableStateOf("")
    var addState by mutableStateOf<AddState>(AddState.Input)
        private set
    private var addJob: Job? = null

    private val loadJob = viewModelScope.launch {
        val (key, list) = withContext(Dispatchers.IO) {
            prefs.getString(KEY, null) to try {
                loadRecipes(file)
            } catch (_: Exception) {
                // Never overwrite a file we could not read: park it so the next save does not destroy it.
                file.renameTo(File(file.path + ".broken-" + System.currentTimeMillis()))
                emptyList()
            }
        }
        apiKey = key
        _recipes.value = list
    }

    // ---------- navigation ----------

    fun open(screen: Screen) { stack = stack + screen }
    fun back() { if (stack.size > 1) stack = stack.dropLast(1) }
    private fun replaceTop(screen: Screen) { stack = stack.dropLast(1) + screen }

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

    /** Saves a new recipe and shows it. */
    fun saveNew(recipe: Recipe, edit: Boolean = false) {
        viewModelScope.launch {
            loadJob.join()
            val id = (_recipes.value.orEmpty().maxOfOrNull { it.id } ?: 0) + 1
            mutate { listOf(recipe.copy(id = id, createdAt = System.currentTimeMillis())) + it }
            stack = listOf(Screen.Library, Screen.Detail(id)) + if (edit) listOf(Screen.Edit(id)) else emptyList()
            addState = AddState.Input
            addUrl = ""
            snackbar = "Rezept gespeichert"
        }
    }

    fun saveEdited(recipe: Recipe) = update { list -> list.map { if (it.id == recipe.id) recipe else it } }
    fun toggleFavorite(id: Long) = update { list -> list.map { if (it.id == id) it.copy(favorite = !it.favorite) else it } }
    fun delete(id: Long) {
        stack = stack.filterNot { it is Screen.Detail && it.id == id || it is Screen.Cook && it.id == id }
        update { list -> list.filterNot { it.id == id } }
    }

    // ---------- settings ----------

    fun saveKey(key: String) {
        apiKey = key.trim()
        keyRejected = false
        prefs.edit().putString(KEY, apiKey).apply()
    }

    fun removeKey() {
        apiKey = null
        keyRejected = false
        prefs.edit().remove(KEY).apply()
    }

    // ---------- add flow ----------

    /** From the share sheet: open Add with the link and start right away. */
    fun shared(url: String) {
        addUrl = url
        stack = listOf(Screen.Library, Screen.Add)
        startAdd(url)
    }

    fun openAdd() {
        if (addState !is AddState.Loading) addState = AddState.Input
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
            addState = AddState.Manual(url, "Instagram hat den Text nicht freigegeben. Bitte Beschreibung kopieren und hier einfügen.", "")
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
        var note: String? = null
        val key = apiKey
        val fromClaude = if (key.isNullOrBlank()) null else try {
            withContext(Dispatchers.IO) { extractWithClaude(key, source) }.also { if (it == null) note = FALLBACK_NOTE }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is HttpException && (e.code == 401 || e.code == 403)) {
                keyRejected = true
                note = "Der Schlüssel wurde abgelehnt. Prüfe ihn in der Anthropic Console."
            } else {
                note = FALLBACK_NOTE
            }
            null
        }
        val recipe = fromClaude ?: parseRecipe(source)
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

    private companion object {
        const val KEY = "api_key"
        const val FALLBACK_NOTE = "Claude war nicht erreichbar – das Rezept wurde offline erkannt. Bitte prüfen."
    }
}
