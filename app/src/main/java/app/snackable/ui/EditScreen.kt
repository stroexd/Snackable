package app.snackable.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.data.display
import app.snackable.extract.parseIngredientLine
import androidx.compose.ui.unit.dp
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.snack
import app.snackable.ui.theme.tile
import app.snackable.ui.theme.Spacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(r: Recipe, isNew: Boolean, vm: SnackableViewModel) {
    var title by remember(r) { mutableStateOf(r.title) }
    var minutes by remember(r) { mutableStateOf(r.totalMinutes?.toString().orEmpty()) }
    var servings by remember(r) { mutableStateOf(r.servings?.toString().orEmpty()) }
    // Each ingredient row: amount text ("200 g") + name; re-parsed with the offline line parser on save.
    val amounts = remember(r) { r.ingredients.map { it.display() }.toMutableStateList() }
    val names = remember(r) { r.ingredients.map { it.name }.toMutableStateList() }
    val sourceLines = remember(r) { r.ingredients.map { it.sourceLine }.toMutableStateList() } // where each row came from; new rows ""
    var dirty by remember(r) { mutableStateOf(false) }
    var photoPicked by remember(r) { mutableStateOf(false) }
    var photoError by remember(r) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            photoError = !vm.pickPhoto(uri)
            if (!photoError) { photoPicked = true; dirty = true }
        }
    }
    val steps = remember(r) { r.steps.toMutableStateList() }
    var titleError by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val focusNew = remember { FocusRequester() }
    var focusIndex by remember { mutableStateOf<Pair<Boolean, Int>?>(null) } // (isIngredient, index)
    var focusTick by remember { mutableIntStateOf(0) }

    fun close() = if (dirty) confirmDiscard = true else vm.back()
    fun save() {
        if (title.isBlank()) {
            titleError = true
            return
        }
        val edited = r.copy(
            title = title.trim(),
            totalMinutes = minutes.toIntOrNull()?.takeIf { it > 0 },
            servings = servings.toIntOrNull()?.takeIf { it > 0 },
            ingredients = amounts.indices.filter { names[it].isNotBlank() || amounts[it].isNotBlank() }
                .map { parseIngredientLine("${amounts[it]} ${names[it]}").copy(sourceLine = sourceLines[it]) },
            steps = steps.map { it.trim() }.filter { it.isNotEmpty() },
        )
        if (isNew) vm.saveNew(edited, photoPicked = photoPicked) else {
            vm.saveEdited(edited, photoPicked)
            vm.back()
        }
    }
    BackHandler { close() }

    Scaffold(
        contentWindowInsets = SafeBars,
        topBar = {
            TopAppBar(
                title = { Text("Rezept bearbeiten") },
                navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.Filled.Close, "Schließen") } },
                actions = { Button(onClick = { save() }, Modifier.padding(end = Spacing.xs)) { Text("Speichern") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            item {
                // Same pastel + sticker as everywhere else, so the photo looks here like it will in the library.
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.snack.tile(r.id)) {
                    Row(
                        Modifier.fillMaxWidth().padding(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        val shown = when {
                            photoPicked -> vm.pendingPhoto
                            isNew && r.thumbnailUrl != null -> previewThumbFile(context.cacheDir, r.thumbnailUrl)
                            else -> thumbFile(context.filesDir, r.id)
                        }
                        PhotoSticker(shown, r.thumbnailUrl.takeIf { !photoPicked }, Sizes.editSticker)
                        FilledTonalButton(
                            onClick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, Modifier.size(20.dp))
                            Text("Foto ändern", Modifier.padding(start = Spacing.xs))
                        }
                    }
                }
                if (photoError) Text("Das Foto konnte nicht gelesen werden.", color = MaterialTheme.colorScheme.error)
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; dirty = true; titleError = false },
                    label = { Text("Titel") },
                    isError = titleError,
                    supportingText = if (titleError) ({ Text("Gib dem Rezept einen Namen.") }) else null,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = Pill,
                    colors = snackFieldColors(),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
                    OutlinedTextField(
                        minutes, { minutes = it.filter(Char::isDigit); dirty = true },
                        Modifier.weight(1f), label = { Text("Zeit (Min)") }, keyboardOptions = numbers, singleLine = true,
                        shape = Pill, colors = snackFieldColors(),
                    )
                    OutlinedTextField(
                        servings, { servings = it.filter(Char::isDigit); dirty = true },
                        Modifier.weight(1f), label = { Text("Portionen") }, keyboardOptions = numbers, singleLine = true,
                        shape = Pill, colors = snackFieldColors(),
                    )
                }
            }
            item { Heading("Zutaten") }
            itemsIndexed(names) { i, _ ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    OutlinedTextField(
                        amounts[i], { amounts[i] = it; dirty = true },
                        Modifier.width(Sizes.amountColumnMin + Spacing.lg)
                            .then(if (focusIndex == (true to i)) Modifier.focusRequester(focusNew) else Modifier),
                        label = { Text("Menge") }, singleLine = true, shape = Pill, colors = snackFieldColors(),
                    )
                    OutlinedTextField(
                        names[i], { names[i] = it; dirty = true }, Modifier.weight(1f),
                        label = { Text("Zutat") }, singleLine = true, shape = Pill, colors = snackFieldColors(),
                    )
                    IconButton(onClick = { amounts.removeAt(i); names.removeAt(i); sourceLines.removeAt(i); dirty = true }) {
                        Icon(Icons.Filled.Delete, "Zutat entfernen")
                    }
                }
            }
            item {
                TextButton(onClick = {
                    amounts += ""; names += ""; sourceLines += ""; dirty = true
                    focusIndex = true to names.lastIndex; focusTick++
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(20.dp))
                    Text("Zutat hinzufügen", Modifier.padding(start = Spacing.xs))
                }
            }
            item { Heading("Schritte") }
            itemsIndexed(steps) { i, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    // Steps run over several lines: content shape (24 dp), not a pill.
                    OutlinedTextField(
                        step, { steps[i] = it; dirty = true },
                        Modifier.weight(1f).then(if (focusIndex == (false to i)) Modifier.focusRequester(focusNew) else Modifier),
                        label = { Text("Schritt ${i + 1}") }, shape = MaterialTheme.shapes.large, colors = snackFieldColors(),
                    )
                    IconButton(onClick = { steps.removeAt(i); dirty = true }) { Icon(Icons.Filled.Delete, "Schritt entfernen") }
                }
            }
            item {
                TextButton(onClick = {
                    steps += ""; dirty = true
                    focusIndex = false to steps.lastIndex; focusTick++
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null, Modifier.size(20.dp))
                    Text("Schritt hinzufügen", Modifier.padding(start = Spacing.xs))
                }
            }
        }
    }
    LaunchedEffect(focusTick) {
        // The new row may still be off-screen in the lazy list; then focus simply stays where it was.
        if (focusTick > 0) { val _ = runCatching { focusNew.requestFocus() } }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Änderungen verwerfen?") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; vm.back() }) { Text("Verwerfen") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Weiter bearbeiten") } },
        )
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = Spacing.lg).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}
