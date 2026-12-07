package app.snackable.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.height
import app.snackable.FillState
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.snack
import app.snackable.ui.theme.tile

// "Rezepttext einfügen" (US10, DESIGN.md §4.2a): fill a saved recipe's missing ingredients or steps from pasted text.
// Same building blocks as Add → Manuell. Closing changes nothing; only "Übernehmen" stores.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FillScreen(r: Recipe, vm: SnackableViewModel) {
    val state = vm.fillState
    Scaffold(
        contentWindowInsets = SafeBars,
        topBar = {
            TopAppBar(
                title = { Text(if (state is FillState.Preview) "Das wird ergänzt" else "Rezepttext einfügen") },
                navigationIcon = { IconButton(onClick = vm::closeFill) { Icon(Icons.Filled.Close, "Schließen") } },
            )
        },
        bottomBar = {
            when (state) {
                is FillState.Input -> PasteButtons(vm::editFillText, "Rezept erkennen", vm.fillText.isNotBlank()) { vm.startFill(r) }
                is FillState.Preview -> BottomButtons {
                    FilledTonalButton(onClick = vm::backToFillInput, modifier = Modifier.height(Sizes.buttonHeight)) { Text("Text ändern") }
                    PrimaryButton(onClick = { vm.applyFill(r.id) }, modifier = Modifier.weight(1f).height(Sizes.buttonHeight)) { Text("Übernehmen") }
                }
                FillState.Loading -> {}
            }
        },
    ) { padding ->
        Crossfade(state, Modifier.padding(padding).consumeWindowInsets(padding).imePadding(), tween(Durations.MEDIUM), label = "fill") { s ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                when (s) {
                    is FillState.Input -> {
                        if (s.error != null) ErrorPanel(s.error.first, s.error.second) else Text(intro(r), style = MaterialTheme.typography.bodyLarge)
                        OriginalButton(r.sourceUrl)
                        PasteField(vm.fillText, vm::editFillText)
                    }
                    FillState.Loading -> LoadingState(listOf("Rezept erkennen"), 0, vm::backToFillInput)
                    is FillState.Preview -> FillPreview(r, s)
                }
            }
        }
    }
}

private fun intro(r: Recipe): String {
    val missing = when {
        r.ingredients.isEmpty() && r.steps.isEmpty() -> "Zutaten und Schritte"
        r.steps.isEmpty() -> "die Schritte"
        else -> "die Zutaten"
    }
    return "In „${r.title}“ fehlen $missing. Kopiere sie aus dem Original und füge sie hier ein."
}

@Composable
private fun FillPreview(r: Recipe, state: FillState.Preview) {
    val p = state.parsed
    val takeIngredients = r.ingredients.isEmpty()
    val takeSteps = r.steps.isEmpty()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Portionen/Zeit are filled in every case when empty (fillFrom), so the preview names them in every case.
    val filled = listOfNotNull(
        p.servings.takeIf { r.servings == null }?.let { count(it, "Portion", "Portionen") },
        p.totalMinutes.takeIf { r.totalMinutes == null }?.let { "$it Min" },
    ).joinToString(" · ").ifEmpty { null }
    val lines = when {
        // Both were missing: name only what the text delivers (no "0 Schritte").
        takeIngredients && takeSteps -> listOf(
            listOfNotNull(
                count(p.ingredients.size, "Zutat", "Zutaten").takeIf { p.ingredients.isNotEmpty() },
                count(p.steps.size, "Schritt", "Schritte").takeIf { p.steps.isNotEmpty() },
            ).joinToString(" · "),
        )
        takeSteps -> listOf("${count(p.steps.size, "Schritt", "Schritte")} ${verb(p.steps.size)} ergänzt, Zutaten bleiben")
        else -> listOf("${count(p.ingredients.size, "Zutat", "Zutaten")} ${verb(p.ingredients.size)} ergänzt, Schritte bleiben")
    } + listOfNotNull(filled)
    val photo = thumbFile(filesDir(), r.id)
    ResultCard(r.title, r.platform.label, lines, MaterialTheme.snack.tile(r.id), photo.takeIf { hasThumb(photo, r.thumbnailUrl) }, r.thumbnailUrl)
    if (takeIngredients) IngredientPreview(p.ingredients, "Mit Sticker markiert ist, was wörtlich in deinem Text steht.")
    if (takeSteps && !takeIngredients) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            p.steps.take(3).forEachIndexed { i, step ->
                Row {
                    Text("${i + 1}", Modifier.width(Spacing.xl), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(step, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (p.steps.size > 3) MoreLine(p.steps.size - 3, Modifier.padding(start = Spacing.xl))
        }
        Text(
            kept(r.ingredients.size, "Zutat", "Zutaten") + if (p.ingredients.isNotEmpty()) " – Zutaten aus dem Text werden nicht übernommen." else ".",
            style = MaterialTheme.typography.bodyMedium, color = muted,
        )
    }
    if (takeIngredients && !takeSteps) {
        Text(
            kept(r.steps.size, "Schritt", "Schritte") + if (p.steps.isNotEmpty()) " – Schritte aus dem Text werden nicht übernommen." else ".",
            style = MaterialTheme.typography.bodyMedium, color = muted,
        )
    }
    state.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
    Text("Titel, Foto und Link bleiben. Dein Text kommt zum Originaltext dazu.", style = MaterialTheme.typography.bodyMedium, color = muted)
}

private fun count(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"
private fun verb(n: Int) = if (n == 1) "wird" else "werden"

/** "Deine 4 Zutaten bleiben, wie sie sind" / "Dein 1 Schritt bleibt, wie er ist". */
private fun kept(n: Int, one: String, many: String) = when {
    n != 1 -> "Deine $n $many bleiben, wie sie sind"
    one == "Zutat" -> "Deine 1 Zutat bleibt, wie sie ist"
    else -> "Dein 1 Schritt bleibt, wie er ist"
}

/** Snackbar after "Übernehmen": what was added, e.g. "8 Zutaten und 6 Schritte ergänzt", "1 Schritt ergänzt". */
fun fillSummary(existing: Recipe, parsed: Recipe): String = listOfNotNull(
    parsed.ingredients.size.takeIf { existing.ingredients.isEmpty() && it > 0 }?.let { count(it, "Zutat", "Zutaten") },
    parsed.steps.size.takeIf { existing.steps.isEmpty() && it > 0 }?.let { count(it, "Schritt", "Schritte") },
).joinToString(" und ") + " ergänzt"
