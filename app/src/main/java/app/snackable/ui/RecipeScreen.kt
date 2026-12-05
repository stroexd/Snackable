package app.snackable.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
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
import app.snackable.ui.theme.ingredientAmount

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

    Scaffold(
        floatingActionButton = {
            if (r.steps.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    text = { Text("Kochmodus") },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    onClick = { vm.open(Screen.Cook(r.id)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    // M3 clears the label's semantics inside ExtendedFAB; without this TalkBack only says "Button".
                    modifier = Modifier.semantics { contentDescription = "Kochmodus" },
                )
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize()) {
                item {
                    if (hasThumb(photo, r.thumbnailUrl)) {
                        Thumb(photo, r.thumbnailUrl, Modifier.fillMaxWidth().height(Sizes.heroHeight))
                    } else {
                        Placeholder(Modifier.fillMaxWidth().statusBarsPadding().height(Sizes.heroHeight - Spacing.lg * 5))
                    }
                }
                item {
                    Column(Modifier.padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg)) {
                        Text(r.title, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            listOfNotNull(r.totalMinutes?.let { "$it Min" }, r.platform.label).joinToString(" · "),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (r.tags.isNotEmpty()) {
                            Text(
                                r.tags.joinToString(" ") { "#$it" },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(start = Spacing.md, end = Spacing.xs, top = Spacing.xl, bottom = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionTitle("Zutaten", Modifier.weight(1f))
                        if (r.servings != null && r.servings > 0) {
                            FilledTonalIconButton(
                                onClick = { lastServings = servings; servings-- },
                                enabled = servings > 1,
                            ) { Text("−", Modifier.semantics { contentDescription = "Eine Portion weniger" }) }
                            Text(
                                "$servings Portionen",
                                Modifier.padding(horizontal = Spacing.xs).semantics { liveRegion = LiveRegionMode.Polite },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (servings != r.servings) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            FilledTonalIconButton(onClick = { lastServings = servings; servings++ }) {
                                Text("+", Modifier.semantics { contentDescription = "Eine Portion mehr" })
                            }
                        }
                    }
                    if (r.servings != null && servings != r.servings) {
                        TextButton(onClick = { lastServings = servings; servings = r.servings }, Modifier.padding(start = Spacing.xs)) {
                            Text("Original: ${r.servings}")
                        }
                    }
                }
                itemsIndexed(r.ingredients) { i, ing ->
                    val isChecked = i in checked
                    val color by animateColorAsState(
                        if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        tween(Durations.SHORT),
                        label = "check",
                    )
                    val deco = if (isChecked) TextDecoration.LineThrough else null
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = Sizes.minTouch)
                            .toggleable(isChecked, role = Role.Checkbox) { if (it) checked += i else checked -= i }
                            .padding(horizontal = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = null)
                        AnimatedContent(
                            targetState = ing.scaled(factor).display(),
                            transitionSpec = {
                                val up = servings > lastServings
                                (slideInVertically(tween(Durations.MEDIUM)) { if (up) it else -it }) togetherWith
                                    (slideOutVertically(tween(Durations.MEDIUM)) { if (up) -it else it })
                            },
                            label = "amount",
                        ) { amount ->
                            Text(
                                amount,
                                Modifier.widthIn(min = Sizes.amountColumnMin),
                                style = MaterialTheme.typography.ingredientAmount,
                                color = color,
                                textAlign = TextAlign.End,
                                textDecoration = deco,
                            )
                        }
                        Column(Modifier.padding(start = Spacing.sm, top = Spacing.xxs, bottom = Spacing.xxs)) {
                            Text(ing.name, style = MaterialTheme.typography.bodyLarge, color = color, textDecoration = deco)
                            if (showSource && ing.sourceLine.isNotBlank()) {
                                Text(
                                    "„${ing.sourceLine}“",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (r.ingredients.any { it.sourceLine.isNotBlank() }) {
                    item {
                        TextButton(onClick = { showSource = !showSource }, Modifier.padding(start = Spacing.xs)) {
                            Text(if (showSource) "Originalzeilen ausblenden" else "Originalzeilen zeigen")
                        }
                    }
                }
                item { SectionTitle("Zubereitung", Modifier.padding(start = Spacing.md, top = Spacing.xl, bottom = Spacing.sm)) }
                if (r.steps.isEmpty()) {
                    item {
                        Column(Modifier.padding(horizontal = Spacing.md)) {
                            Text("Keine Schritte erkannt.", style = MaterialTheme.typography.bodyLarge)
                            TextButton(onClick = { vm.open(Screen.Edit(r.id)) }) { Text("Schritte ergänzen") }
                        }
                    }
                }
                itemsIndexed(r.steps) { i, step ->
                    Row(Modifier.padding(start = Spacing.md, end = Spacing.md, top = if (i > 0) Spacing.md else 0.dp)) {
                        Text(
                            "${i + 1}",
                            Modifier.width(Spacing.xl),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(step, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                item {
                    // Text buttons follow the last step directly: their own 48-dp touch area is the gap (no extra spacer).
                    Column(Modifier.padding(start = Spacing.xs, end = Spacing.xs, top = Spacing.xs).navigationBarsPadding()) {
                        TextButton(onClick = { runCatching { uri.openUri(r.sourceUrl) } }) { Text("Originalvideo öffnen") }
                        r.websiteUrl?.let { site -> TextButton(onClick = { runCatching { uri.openUri(site) } }) { Text("Rezeptseite öffnen") } }
                        TextButton(onClick = { showRaw = !showRaw }) { Text(if (showRaw) "Originaltext ausblenden" else "Originaltext") }
                        if (showRaw) {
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
            TopBar(r, scrolled, vm)
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun TopBar(r: Recipe, scrolled: Boolean, vm: SnackableViewModel) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Paper-coloured discs: readable on any photo and clearly set off the (darker) ruled placeholder.
    val disc = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    Surface(color = if (scrolled) MaterialTheme.colorScheme.surface else Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.xs, vertical = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            FilledTonalIconButton(onClick = vm::back, colors = disc) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
            Text(
                if (scrolled) r.title else "",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FilledTonalIconButton(onClick = { vm.toggleFavorite(r.id) }, colors = disc) {
                Icon(
                    Icons.Filled.Star,
                    if (r.favorite) "Favorit entfernen" else "Als Favorit markieren",
                    tint = if (r.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                FilledTonalIconButton(onClick = { menu = true }, colors = disc) { Icon(Icons.Filled.MoreVert, "Weitere Optionen") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Bearbeiten") }, onClick = { menu = false; vm.open(Screen.Edit(r.id)) })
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
