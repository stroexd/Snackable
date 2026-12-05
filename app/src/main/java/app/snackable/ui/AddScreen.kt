package app.snackable.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.snackable.AddState
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.display
import app.snackable.extract.detectPlatform
import app.snackable.extract.firstUrl
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.ingredientAmount
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(vm: SnackableViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rezept hinzufügen") },
                navigationIcon = { IconButton(onClick = vm::closeAdd) { Icon(Icons.Filled.Close, "Schließen") } },
            )
        },
    ) { padding ->
        Crossfade(vm.addState, Modifier.padding(padding).imePadding(), tween(Durations.MEDIUM), label = "add") { state ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                when (state) {
                    AddState.Input -> InputState(vm)
                    is AddState.Loading -> LoadingState(state.step, vm::cancelAdd)
                    is AddState.Result -> ResultState(state, vm)
                    is AddState.Failed -> FailedState(state, vm)
                    is AddState.Manual -> ManualState(state, vm)
                }
            }
        }
    }
}

@Composable
private fun InputState(vm: SnackableViewModel) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val url = firstUrl(vm.addUrl) ?: vm.addUrl.trim()
    val valid = detectPlatform(url) != null
    val showError = vm.addUrl.isNotBlank() && !valid
    OutlinedTextField(
        value = vm.addUrl,
        onValueChange = { vm.addUrl = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Link zum Video") },
        singleLine = true,
        isError = showError,
        supportingText = {
            Text(if (showError) "Das ist kein Link von TikTok, Instagram oder YouTube." else "TikTok, Instagram Reels oder YouTube Shorts")
        },
        trailingIcon = {
            TextButton(onClick = {
                // Clipboard is read only on tap (Android shows a paste notice).
                scope.launch {
                    clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                        ?.let { vm.addUrl = firstUrl(it) ?: it }
                }
            }) { Text("Einfügen") }
        },
    )
    Button(onClick = { vm.startAdd(url) }, enabled = valid, modifier = Modifier.fillMaxWidth()) { Text("Rezept laden") }
}

@Composable
private fun LoadingState(step: Int, onCancel: () -> Unit) {
    listOf("Link öffnen", "Beschreibung lesen", "Rezept erkennen").forEachIndexed { i, label ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = i.compareTo(step),
                    transitionSpec = { fadeIn(tween(Durations.SHORT)) togetherWith fadeOut(tween(Durations.SHORT)) },
                    label = "step",
                ) { cmp ->
                    when {
                        cmp < 0 -> Icon(Icons.Filled.Check, contentDescription = "Erledigt", tint = MaterialTheme.colorScheme.primary)
                        cmp == 0 -> CircularProgressIndicator(Modifier.size(24.dp))
                        else -> Box(Modifier.size(24.dp))
                    }
                }
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (i > step) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
    TextButton(onClick = onCancel) { Text("Abbrechen") }
}

@Composable
private fun ResultState(state: AddState.Result, vm: SnackableViewModel) {
    val r = state.recipe
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        val cacheDir = LocalContext.current.cacheDir
        Thumb(previewThumbFile(cacheDir, r.thumbnailUrl.orEmpty()), r.thumbnailUrl, Modifier.size(Sizes.listThumb).clip(MaterialTheme.shapes.medium))
        Column {
            Text(r.title, style = MaterialTheme.typography.titleLarge)
            Text(
                "${r.ingredients.size} Zutaten · ${r.steps.size} Schritte",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        r.ingredients.take(3).forEach { AmountRow(it.display(), it.name) }
    }
    state.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    Button(onClick = { vm.saveNew(r) }, modifier = Modifier.fillMaxWidth()) { Text("Speichern") }
    FilledTonalButton(onClick = { vm.open(Screen.Edit(null)) }, modifier = Modifier.fillMaxWidth()) { Text("Bearbeiten") }
}

@Composable
private fun FailedState(state: AddState.Failed, vm: SnackableViewModel) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
        Row(Modifier.fillMaxWidth().padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Filled.Warning, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(state.title, style = MaterialTheme.typography.titleMedium)
                Text(state.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    // Primary + its text-button alternatives form one group: no extra gap on top of the buttons' own 48-dp height.
    Column {
        Button(onClick = { vm.manualOpen(state.url, state.prefill) }, modifier = Modifier.fillMaxWidth()) {
            Text("Beschreibung manuell einfügen")
        }
        TextButton(onClick = { vm.startAdd(state.url) }) { Text("Erneut versuchen") }
        state.draft?.let { draft ->
            TextButton(onClick = { vm.saveNew(draft, edit = true) }) { Text("Kein Rezept erkannt – trotzdem speichern und bearbeiten") }
        }
    }
}

@Composable
private fun ManualState(state: AddState.Manual, vm: SnackableViewModel) {
    var text by rememberSaveable(state) { mutableStateOf(state.prefill) }
    state.hint?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Rezepttext") },
        minLines = 8,
        supportingText = { Text("Zutaten und Schritte reichen – Formatierung egal.") },
    )
    Button(onClick = { vm.manualSubmit(state.url, text) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Text("Rezept erkennen")
    }
}

/** The signature amount column: right-aligned tabular amount, then the name. */
@Composable
fun AmountRow(amount: String, name: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            amount,
            style = MaterialTheme.typography.ingredientAmount,
            color = color,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = Sizes.amountColumnMin),
        )
        Text(name, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.padding(start = Spacing.sm))
    }
}
