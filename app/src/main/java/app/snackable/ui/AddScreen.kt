package app.snackable.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.snackable.AddState
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.display
import app.snackable.extract.detectPlatform
import app.snackable.extract.firstUrl
import app.snackable.extract.instagramOpenUrl
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.ingredientAmount
import app.snackable.ui.theme.snack
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(vm: SnackableViewModel) {
    Scaffold(
        contentWindowInsets = SafeBars,
        topBar = {
            TopAppBar(
                title = { Text(if (vm.addState is AddState.Result) "Rezept gefunden" else "Rezept hinzufügen") },
                navigationIcon = { IconButton(onClick = vm::closeAdd) { Icon(Icons.Filled.Close, "Schließen") } },
            )
        },
        bottomBar = {
            // Decision screen: the two actions sit fixed at the bottom, side by side.
            (vm.addState as? AddState.Result)?.let { state ->
                BottomButtons {
                    FilledTonalButton(
                        onClick = { vm.open(Screen.Edit(null)) },
                        modifier = Modifier.height(Sizes.buttonHeight),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, Modifier.size(20.dp))
                        Text("Bearbeiten", Modifier.padding(start = Spacing.xs))
                    }
                    Button(onClick = { vm.saveNew(state.recipe) }, modifier = Modifier.weight(1f).height(Sizes.buttonHeight)) { Text("Speichern") }
                }
            }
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
                    is AddState.Result -> ResultState(state)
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
        shape = Pill,
        colors = snackFieldColors(),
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
    Button(onClick = { vm.startAdd(url) }, enabled = valid, modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight)) { Text("Rezept laden") }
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
private fun ResultState(state: AddState.Result) {
    val r = state.recipe
    val cacheDir = LocalContext.current.cacheDir
    val thumb = previewThumbFile(cacheDir, r.thumbnailUrl.orEmpty())
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (r.thumbnailUrl != null) {
                Box(
                    Modifier.width(120.dp).fillMaxHeight().heightIn(min = 140.dp).background(MaterialTheme.snack.tiles.first()),
                    contentAlignment = Alignment.Center,
                ) { PhotoSticker(thumb, r.thumbnailUrl, 100.dp) }
            }
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(r.title, style = MaterialTheme.typography.titleLarge)
                Text(r.platform.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${r.ingredients.size} Zutaten · ${r.steps.size} Schritte",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val verbatim = r.ingredients.any { it.sourceLine.isNotBlank() }
    if (verbatim) {
        Text(
            "Mit Sticker markiert ist, was wörtlich in der Beschreibung steht.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        r.ingredients.take(4).forEach { AmountRow(it.display(), it.name, sticker = it.sourceLine.isNotBlank()) }
        if (r.ingredients.size > 4) {
            Text("und ${r.ingredients.size - 4} weitere", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    state.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
private fun FailedState(state: AddState.Failed, vm: SnackableViewModel) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.large) {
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
        Button(onClick = { vm.manualOpen(state.url, state.prefill) }, modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight)) {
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
    val clipboard = LocalClipboard.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    state.hint?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    // The caption lives in the post: one tap there, one tap back to paste.
    if (state.hint != null) OutlinedButton(onClick = { val _ = runCatching { uri.openUri(instagramOpenUrl(state.url)) } }, Modifier.fillMaxWidth()) { Text("Beitrag öffnen") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Rezepttext") },
        minLines = 8,
        shape = MaterialTheme.shapes.large,
        colors = snackFieldColors(),
        supportingText = { Text("Zutaten und Schritte reichen – Formatierung egal.") },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        FilledTonalButton(
            onClick = { scope.launch { clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { text = it.toString() } } },
            modifier = Modifier.height(Sizes.buttonHeight),
        ) { Text("Einfügen") }
        Button(onClick = { vm.manualSubmit(state.url, text) }, enabled = text.isNotBlank(), modifier = Modifier.weight(1f).height(Sizes.buttonHeight)) {
            Text("Rezept erkennen")
        }
    }
}

/** Amount column, then the name. Amounts that stand verbatim in the original are stickers, typed ones stay plain. */
@Composable
fun AmountRow(amount: String, name: String, modifier: Modifier = Modifier, sticker: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.widthIn(min = Sizes.amountColumnMin)) {
            when {
                amount.isBlank() -> {}
                sticker -> AmountSticker(amount)
                else -> Text(
                    amount,
                    Modifier.padding(start = Spacing.xs),
                    style = MaterialTheme.typography.ingredientAmount,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = Spacing.sm))
    }
}
