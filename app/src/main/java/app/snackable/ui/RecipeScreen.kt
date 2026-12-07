package app.snackable.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.data.display
import app.snackable.data.scaled
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.ingredientAmount
import app.snackable.ui.theme.snack
import app.snackable.ui.theme.sourceQuote
import app.snackable.ui.theme.tile

@Composable
fun RecipeScreen(r: Recipe, vm: SnackableViewModel) {
    val list = rememberLazyListState()
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    var servings by rememberSaveable(r.id, r.servings) { mutableIntStateOf(r.servings ?: 0) }
    var lastServings by remember { mutableIntStateOf(servings) }
    val checked = remember(r.id) { mutableStateListOf<Int>() } // per visit only, never persisted
    var showRaw by rememberSaveable { mutableStateOf(false) }
    var showSource by rememberSaveable { mutableStateOf(false) }
    val photo = thumbFile(filesDir(), r.id)
    val factor = if (r.servings != null && r.servings > 0) servings.toDouble() / r.servings else 1.0
    val uri = LocalUriHandler.current
    // Landscape phone (~320 dp tall): a floating "Kochen" would sit on the servings stepper, so it moves into the top bar.
    val shortScreen = isShortScreen()
    val proven = r.ingredients.count { it.sourceLine.isNotBlank() }

    Scaffold(
        floatingActionButton = {
            if (r.steps.isNotEmpty() && !shortScreen) {
                ExtendedFloatingActionButton(
                    text = { Text("Kochen") },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    onClick = { vm.open(Screen.Cook(r.id)) },
                    shape = Pill,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    // M3 clears the label's semantics inside ExtendedFAB; without this TalkBack only says "Button".
                    // contentWindowInsets is 0 (hero runs under the status bar), so the FAB must clear the navigation bar itself.
                    modifier = Modifier.windowInsetsPadding(SafeBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                        .semantics { contentDescription = "Kochen" },
                )
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        // Landscape: keep everything off the side navigation bar and the camera cutout.
        Box(Modifier.fillMaxSize().padding(padding).windowInsetsPadding(SafeBars.only(WindowInsetsSides.Horizontal))) {
            // Loading ends: the content crossfades in place (250 ms), no snackbar, no focus change.
            Crossfade(r.pending, Modifier.fillMaxSize(), tween(Durations.MEDIUM), label = "pending") { pending ->
            LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                item { RecipeHero(r, photo, proven) }
                item { RecipeHeader(r, proven) }
                if (pending) {
                    item { PendingBlock() }
                } else if (r.ingredients.isEmpty() && r.steps.isEmpty()) {
                    item { NoRecipeBlock(r, vm, primaryInBar = shortScreen) }
                } else {
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg, bottom = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionTitle("Zutaten", Modifier.weight(1f))
                            // Nothing to scale without ingredients.
                            if (r.servings != null && r.servings > 0 && r.ingredients.isNotEmpty()) {
                                ServingsStepper(
                                    servings,
                                    onMinus = { lastServings = servings; servings-- },
                                    onPlus = { lastServings = servings; servings++ },
                                )
                            }
                        }
                        if (r.servings != null && servings != r.servings && r.ingredients.isNotEmpty()) {
                            TextButton(onClick = { lastServings = servings; servings = r.servings }, Modifier.padding(start = Spacing.xs)) {
                                Text("Original: ${r.servings}")
                            }
                        }
                    }
                    if (r.ingredients.isEmpty()) item { Missing("Keine Zutaten erkannt.", "Zutaten selbst eintragen", r.id, vm) }
                    itemsIndexed(r.ingredients) { i, ing ->
                        IngredientRow(
                            ing,
                            amount = ing.scaled(factor).display(),
                            growing = servings > lastServings,
                            checked = i in checked,
                            onCheck = { if (it) checked += i else checked -= i },
                            markHandAdded = proven > 0,
                            showSource = showSource,
                            platform = r.platform,
                        )
                    }
                    if (r.ingredients.any { it.sourceLine.isNotBlank() }) {
                        item {
                            TextButton(onClick = { showSource = !showSource }, Modifier.padding(start = Spacing.xs)) {
                                Text(if (showSource) "Originalzeilen ausblenden" else "Originalzeilen zeigen")
                            }
                        }
                    }
                    item { SectionTitle("Zubereitung", Modifier.padding(start = Spacing.md, top = Spacing.xl, bottom = Spacing.sm)) }
                    if (r.steps.isEmpty()) item { Missing("Keine Schritte erkannt.", "Schritte selbst eintragen", r.id, vm) }
                    itemsIndexed(r.steps) { i, step ->
                        Row(Modifier.padding(start = Spacing.md, end = Spacing.md, top = if (i > 0) Spacing.md else 0.dp)) {
                            Text(
                                "${i + 1}",
                                Modifier.width(Spacing.xl),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(step, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                item {
                    // Text buttons follow the last step directly: their own 48-dp touch area is the gap (no extra spacer).
                    Column(Modifier.padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.xs).navigationBarsPadding()) {
                        TextButton(onClick = { val _ = runCatching { uri.openUri(r.sourceUrl) } }) { Text("Originalvideo öffnen") }
                        r.websiteUrl?.let { site -> TextButton(onClick = { val _ = runCatching { uri.openUri(site) } }) { Text("Rezeptseite öffnen") } }
                        // Still loading: there is no original text yet.
                        if (!r.pending) TextButton(onClick = { showRaw = !showRaw }) { Text(if (showRaw) "Originaltext ausblenden" else "Originaltext") }
                        if (showRaw && !r.pending) {
                            Text(
                                r.rawText,
                                Modifier.padding(horizontal = Spacing.sm),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(Spacing.xxxl * 2))
                    }
                }
            }
            }
            TopBar(
                r, scrolled, vm,
                cookInBar = shortScreen && r.steps.isNotEmpty(),
                fillInBar = shortScreen && !r.pending && r.steps.isEmpty() && r.ingredients.isEmpty(),
            )
            // The list scrolls under the navigation bar: give the bar the page colour so text never runs behind its buttons.
            Spacer(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface).windowInsetsBottomHeight(WindowInsets.navigationBars),
            )
        }
    }
}

/**
 * Neither ingredients nor steps: instead of both sections, one block whose primary action is pasting the copied text
 * (DESIGN.md §4.3). No "Kochen" without steps, so this is the screen's only filled button. On a short (landscape)
 * screen it moves into the top bar like "Kochen" does, and the block keeps a text button.
 */
@Composable
private fun NoRecipeBlock(r: Recipe, vm: SnackableViewModel, primaryInBar: Boolean) {
    Column(Modifier.widthIn(max = Sizes.contentMaxWidth).padding(top = Spacing.xl)) {
        Column(Modifier.padding(horizontal = Spacing.md)) {
            SectionTitle("Kein Rezept erkannt.")
            Text(
                "Füge den kopierten Text ein. Snackable übernimmt Zutaten und Schritte daraus – Titel, Foto und Link bleiben.",
                Modifier.padding(top = Spacing.sm, bottom = Spacing.md),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!primaryInBar) {
                PrimaryButton(onClick = { vm.openFill(r.id) }, Modifier.fillMaxWidth().height(Sizes.buttonHeight)) { Text("Rezepttext einfügen") }
            }
        }
        if (primaryInBar) TextButton(onClick = { vm.openFill(r.id) }, Modifier.padding(start = Spacing.xs)) { Text("Rezepttext einfügen") }
        TextButton(onClick = { vm.open(Screen.Edit(r.id)) }, Modifier.padding(start = Spacing.xs)) { Text("Selbst eintragen") }
    }
}

/**
 * Quick-saved and still loading (DESIGN.md §4.3): the spinner row is a polite live region, no primary action, no
 * "Kochen". The text button "Originalvideo öffnen" follows below as always. When loading ends the content changes in place.
 */
@Composable
private fun PendingBlock() {
    Column(Modifier.widthIn(max = Sizes.contentMaxWidth).padding(start = Spacing.md, end = Spacing.md, top = Spacing.xl)) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
            Text("Rezept wird geladen…", style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            "Das dauert meist nur ein paar Sekunden. Du kannst die App solange verlassen.",
            Modifier.padding(top = Spacing.xs),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Keine Schritte erkannt." with the two ways to fill the gap; the buttons name their object (TalkBack reads them alone). */
@Composable
private fun Missing(text: String, selfLabel: String, id: Long, vm: SnackableViewModel) {
    Column {
        Text(text, Modifier.padding(horizontal = Spacing.md), style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = { vm.openFill(id) }, Modifier.padding(start = Spacing.xs)) { Text("Rezepttext einfügen") }
        TextButton(onClick = { vm.open(Screen.Edit(id)) }, Modifier.padding(start = Spacing.xs)) { Text(selfLabel) }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun TopBar(r: Recipe, scrolled: Boolean, vm: SnackableViewModel, cookInBar: Boolean, fillInBar: Boolean) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Card-coloured discs: readable on every pastel hero.
    val disc = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    Surface(color = if (scrolled) MaterialTheme.colorScheme.surface else Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.xs, vertical = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            FilledTonalIconButton(onClick = vm::back, colors = disc) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
            // Left, next to Back: the top-right corner is where picture-in-picture players usually park.
            if (cookInBar) {
                PrimaryButton(onClick = { vm.open(Screen.Cook(r.id)) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, Modifier.size(20.dp))
                    Text("Kochen", Modifier.padding(start = Spacing.xs))
                }
            }
            // Same rule for the empty recipe: below the hero its filled button would sit under the fold.
            if (fillInBar) {
                PrimaryButton(onClick = { vm.openFill(r.id) }) { Text("Rezepttext einfügen") }
            }
            Text(
                if (scrolled) r.title else "",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalIconButton(onClick = { vm.toggleFavorite(r.id) }, colors = disc) {
                Icon(
                    if (r.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (r.favorite) "Favorit entfernen" else "Als Favorit markieren",
                    tint = if (r.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            Box {
                FilledTonalIconButton(onClick = { menu = true }, colors = disc) { Icon(Icons.Filled.MoreVert, "Weitere Optionen") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    // Not while loading: an edit and the arriving recipe would write over each other.
                    if (!r.pending) DropdownMenuItem(text = { Text("Bearbeiten") }, onClick = { menu = false; vm.open(Screen.Edit(r.id)) })
                    DropdownMenuItem(text = { Text("Teilen") }, onClick = {
                        menu = false
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${r.title}\n${r.sourceUrl}")
                        context.startActivity(Intent.createChooser(send, null))
                    })
                    DropdownMenuItem(text = { Text("Löschen") }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Rezept löschen?") },
            text = { Text("„${r.title}“ wird endgültig entfernt.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(r.id) }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}
