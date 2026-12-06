package app.snackable.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.snackable.AddState
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.Ingredient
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
import java.io.File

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
            // Decision screens: the two actions sit fixed at the bottom, side by side.
            when (val state = vm.addState) {
                is AddState.Result -> BottomButtons {
                    FilledTonalButton(
                        onClick = { vm.open(Screen.Edit(null)) },
                        modifier = Modifier.height(Sizes.buttonHeight),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, Modifier.size(20.dp))
                        Text("Bearbeiten", Modifier.padding(start = Spacing.xs))
                    }
                    PrimaryButton(onClick = { vm.saveNew(state.recipe) }, modifier = Modifier.weight(1f).height(Sizes.buttonHeight)) { Text("Speichern") }
                }
                is AddState.Manual -> PasteButtons({ vm.manualText = it }, "Rezept erkennen", vm.manualText.isNotBlank()) {
                    vm.manualSubmit(state.url, vm.manualText)
                }
                else -> {}
            }
        },
    ) { padding ->
        // The bottom buttons already rise with the keyboard: only the rest of the keyboard's height is added here.
        Crossfade(vm.addState, Modifier.padding(padding).consumeWindowInsets(padding).imePadding(), tween(Durations.MEDIUM), label = "add") { state ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                when (state) {
                    AddState.Input -> InputState(vm)
                    is AddState.Loading -> LoadingState(listOf("Link öffnen", "Beschreibung lesen", "Rezept erkennen"), state.step, vm::cancelAdd)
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
    PrimaryButton(onClick = { vm.startAdd(url) }, enabled = valid, modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight)) { Text("Rezept laden") }
}

/** One row per step: spinner on the active one, check marks before it. TalkBack announces the rows as they change. */
@Composable
fun LoadingState(labels: List<String>, step: Int, onCancel: () -> Unit) {
    labels.forEachIndexed { i, label ->
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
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
    val thumb = previewThumbFile(LocalContext.current.cacheDir, r.thumbnailUrl.orEmpty())
    ResultCard(
        r.title, r.platform.label, listOf("${r.ingredients.size} Zutaten · ${r.steps.size} Schritte"),
        MaterialTheme.snack.tiles.first(), thumb.takeIf { r.thumbnailUrl != null }, r.thumbnailUrl,
    )
    IngredientPreview(r.ingredients, "Mit Sticker markiert ist, was wörtlich in der Beschreibung steht.")
    state.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

/** White card: the recipe's pastel with its photo sticker on the left (only with a photo), title and facts on the right. */
@Composable
fun ResultCard(title: String, platform: String, lines: List<String>, tile: Color, photo: File?, url: String?) {
    Surface(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (photo != null) {
                Box(
                    Modifier.width(120.dp).fillMaxHeight().heightIn(min = 140.dp).background(tile),
                    contentAlignment = Alignment.Center,
                ) { PhotoSticker(photo, url, 100.dp) }
            }
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                (listOf(platform) + lines).forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The first 4 ingredients (verbatim amounts as stickers, explained by [verbatimHint]), then "und {n} weitere". */
@Composable
fun IngredientPreview(ingredients: List<Ingredient>, verbatimHint: String) {
    if (ingredients.any { it.sourceLine.isNotBlank() }) {
        Text(verbatimHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ingredients.take(4).forEach { AmountRow(it.display(), it.name, sticker = it.sourceLine.isNotBlank()) }
        if (ingredients.size > 4) MoreLine(ingredients.size - 4)
    }
}

@Composable
fun MoreLine(n: Int, modifier: Modifier = Modifier) =
    Text("und $n weitere", modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** errorContainer panel: warning icon, title, explanation. Read out by TalkBack when it appears. */
@Composable
fun ErrorPanel(title: String, message: String) {
    Surface(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(Modifier.fillMaxWidth().padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Filled.Warning, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** "Original öffnen": the text to copy lives in the post. One tap there, one tap back to paste. */
@Composable
fun OriginalButton(url: String) {
    val uri = LocalUriHandler.current
    // Tomato label and an `outline` edge as in the mockup: material3 1.5's defaults (onSurfaceVariant, outlineVariant at 1.2:1) read as disabled.
    OutlinedButton(
        onClick = { val _ = runCatching { uri.openUri(instagramOpenUrl(url)) } },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) { Text("Original öffnen") }
}

/** The multi-line field for pasted recipe text (Add → Manuell and "Rezepttext einfügen"). */
@Composable
fun PasteField(text: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Rezepttext") },
        minLines = if (isShortScreen()) 3 else 8,
        shape = MaterialTheme.shapes.large,
        colors = snackFieldColors(),
        supportingText = { Text("Zutaten und Schritte reichen – Formatierung egal.") },
    )
}

/** Fixed at the bottom under a [PasteField]: tonal "Einfügen" (reads the clipboard only on tap) + the primary action. */
@Composable
fun PasteButtons(onPaste: (String) -> Unit, label: String, enabled: Boolean, onClick: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    BottomButtons {
        FilledTonalButton(
            onClick = { scope.launch { clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { onPaste(it.toString()) } } },
            modifier = Modifier.height(Sizes.buttonHeight),
        ) { Text("Einfügen") }
        PrimaryButton(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f).height(Sizes.buttonHeight)) { Text(label) }
    }
}

@Composable
private fun FailedState(state: AddState.Failed, vm: SnackableViewModel) {
    ErrorPanel(state.title, state.message)
    // Primary + its text-button alternatives form one group: no extra gap on top of the buttons' own 48-dp height.
    Column {
        PrimaryButton(onClick = { vm.manualOpen(state.url, state.prefill) }, modifier = Modifier.fillMaxWidth().height(Sizes.buttonHeight)) {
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
    state.hint?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    OriginalButton(state.url)
    PasteField(vm.manualText) { vm.manualText = it }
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
