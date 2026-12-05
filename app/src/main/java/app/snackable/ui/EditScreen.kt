package app.snackable.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.data.display
import app.snackable.extract.parseIngredientLine
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(r: Recipe, isNew: Boolean, vm: SnackableViewModel) {
    var title by remember(r) { mutableStateOf(r.title) }
    var minutes by remember(r) { mutableStateOf(r.totalMinutes?.toString().orEmpty()) }
    var servings by remember(r) { mutableStateOf(r.servings?.toString().orEmpty()) }
    // Each ingredient row: amount text ("200 g") + name; re-parsed with the offline line parser on save.
    val amounts = remember(r) { r.ingredients.map { it.display() }.toMutableStateList() }
    val names = remember(r) { r.ingredients.map { it.name }.toMutableStateList() }
    val steps = remember(r) { r.steps.toMutableStateList() }
    var dirty by remember(r) { mutableStateOf(false) }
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
                .map { parseIngredientLine("${amounts[it]} ${names[it]}") },
            steps = steps.map { it.trim() }.filter { it.isNotEmpty() },
        )
        if (isNew) vm.saveNew(edited) else {
            vm.saveEdited(edited)
            vm.back()
        }
    }
    BackHandler { close() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rezept bearbeiten") },
                navigationIcon = { IconButton(onClick = { close() }) { Icon(Icons.Filled.Close, "Schließen") } },
                actions = { TextButton(onClick = { save() }) { Text("Speichern") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            item {
                TextField(
                    value = title,
                    onValueChange = { title = it; dirty = true; titleError = false },
                    label = { Text("Titel") },
                    isError = titleError,
                    supportingText = if (titleError) ({ Text("Gib dem Rezept einen Namen.") }) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
                    TextField(
                        minutes, { minutes = it.filter(Char::isDigit); dirty = true },
                        Modifier.weight(1f), label = { Text("Zeit (Min)") }, keyboardOptions = numbers, singleLine = true,
                    )
                    TextField(
                        servings, { servings = it.filter(Char::isDigit); dirty = true },
                        Modifier.weight(1f), label = { Text("Portionen") }, keyboardOptions = numbers, singleLine = true,
                    )
                }
            }
            item { Heading("Zutaten") }
            itemsIndexed(names) { i, _ ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    TextField(
                        amounts[i], { amounts[i] = it; dirty = true },
                        Modifier.width(Sizes.amountColumnMin + Spacing.lg)
                            .then(if (focusIndex == (true to i)) Modifier.focusRequester(focusNew) else Modifier),
                        label = { Text("Menge") }, singleLine = true,
                    )
                    TextField(names[i], { names[i] = it; dirty = true }, Modifier.weight(1f), label = { Text("Zutat") })
                    IconButton(onClick = { amounts.removeAt(i); names.removeAt(i); dirty = true }) {
                        Icon(Icons.Filled.Delete, "Zutat entfernen")
                    }
                }
            }
            item {
                TextButton(onClick = {
                    amounts += ""; names += ""; dirty = true
                    focusIndex = true to names.lastIndex; focusTick++
                }) { Text("+ Zutat hinzufügen") }
            }
            item { Heading("Schritte") }
            itemsIndexed(steps) { i, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    TextField(
                        step, { steps[i] = it; dirty = true },
                        Modifier.weight(1f).then(if (focusIndex == (false to i)) Modifier.focusRequester(focusNew) else Modifier),
                        label = { Text("Schritt ${i + 1}") },
                    )
                    IconButton(onClick = { steps.removeAt(i); dirty = true }) { Icon(Icons.Filled.Delete, "Schritt entfernen") }
                }
            }
            item {
                TextButton(onClick = {
                    steps += ""; dirty = true
                    focusIndex = false to steps.lastIndex; focusTick++
                }) { Text("+ Schritt hinzufügen") }
            }
        }
    }
    LaunchedEffect(focusTick) {
        // The new row may still be off-screen in the lazy list; then focus simply stays where it was.
        if (focusTick > 0) runCatching { focusNew.requestFocus() }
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
