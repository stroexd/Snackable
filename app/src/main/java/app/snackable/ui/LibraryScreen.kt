package app.snackable.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.snackable.R
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.data.withoutRecipe
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.snack
import app.snackable.ui.theme.tile

@Composable
fun LibraryScreen(recipes: List<Recipe>?, vm: SnackableViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    val grid = rememberLazyGridState()
    val expanded by remember { derivedStateOf { grid.firstVisibleItemIndex == 0 } }
    val density = LocalDensity.current
    val narrow = with(density) { LocalWindowInfo.current.containerSize.width.toDp() } < 360.dp || density.fontScale >= 1.5f
    // Tiles keep their size: 2 columns on a phone, more in landscape or on tablets; 1 when narrow or with huge text.
    val cols = if (narrow) GridCells.Fixed(1) else GridCells.Adaptive(Sizes.tileMinWidth)

    val shown = recipes?.filter { r ->
        (!favoritesOnly || r.favorite) && (query.isBlank() ||
            r.title.contains(query.trim(), ignoreCase = true) ||
            r.ingredients.any { it.name.contains(query.trim(), ignoreCase = true) })
    }?.sortedByDescending { it.createdAt }

    Scaffold(
        contentWindowInsets = SafeBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Rezept hinzufügen") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                expanded = expanded,
                onClick = vm::openAdd,
                shape = Pill,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                // M3 clears the label's semantics inside ExtendedFAB; without this TalkBack only says "Button".
                modifier = Modifier.clearSides().semantics { contentDescription = "Rezept hinzufügen" },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = cols,
            state = grid,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = Spacing.md, end = Spacing.md, bottom = Spacing.xxxl * 2),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    val wordmark = Modifier.padding(start = Spacing.xxs, top = Spacing.md, bottom = Spacing.md).semantics { heading() }
                    if (density.fontScale >= 1.5f) {
                        // Huge text: the entry moves under the wordmark (DESIGN.md §4.1).
                        Wordmark(Modifier.padding(start = Spacing.xxs, top = Spacing.md).semantics { heading() })
                        DiscoverEntry(vm::openDiscover, Modifier.padding(top = Spacing.xs, bottom = Spacing.xs))
                    } else {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Wordmark(wordmark)
                            DiscoverEntry(vm::openDiscover)
                        }
                    }
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, Pill),
                        placeholder = { Text("Rezepte und Zutaten durchsuchen") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = Pill,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    if (!recipes.isNullOrEmpty()) {
                        Row(Modifier.padding(top = Spacing.xxs), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            // material3 1.5 draws the unselected border in outlineVariant (1.2:1 on surface); outline keeps controls >= 3:1.
                            FilterChip(
                                selected = !favoritesOnly,
                                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = !favoritesOnly, borderColor = MaterialTheme.colorScheme.outline),
                                onClick = { favoritesOnly = false },
                                label = { Text("Alle ${recipes.size}") },
                                leadingIcon = if (!favoritesOnly) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                                } else null,
                            )
                            FilterChip(
                                selected = favoritesOnly,
                                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = favoritesOnly, borderColor = MaterialTheme.colorScheme.outline),
                                onClick = { favoritesOnly = true },
                                label = { Text("Favoriten") },
                                leadingIcon = if (favoritesOnly) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                                } else null,
                            )
                        }
                    }
                }
            }
            when {
                shown == null -> items(4) { SkeletonCard() }
                recipes.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) { EmptyLibrary() }
                shown.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(top = Spacing.lg)) {
                        Text(
                            if (query.isBlank()) "Noch keine Favoriten." else "Kein Rezept zu „${query.trim()}“",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        TextButton(onClick = { query = ""; favoritesOnly = false }) { Text("Suche löschen") }
                    }
                }
                else -> items(shown, key = { it.id }) { RecipeCard(it) { vm.open(Screen.Detail(it.id)) } }
            }
        }
    }
}

/** Secondary entry to "Entdecken": an outlined pill; the FAB stays the one primary action. */
@Composable
private fun DiscoverEntry(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(start = Spacing.sm, end = Spacing.md),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        Icon(painterResource(R.drawable.ic_explore), contentDescription = null, Modifier.size(18.dp))
        Text("Entdecken", Modifier.padding(start = Spacing.xs))
    }
}

@Composable
private fun RecipeCard(r: Recipe, onClick: () -> Unit) {
    val photo = thumbFile(filesDir(), r.id)
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(Sizes.tileArt).background(MaterialTheme.snack.tile(r.id)),
                contentAlignment = Alignment.Center,
            ) {
                if (r.pending) {
                    PendingSlot()
                } else if (hasThumb(photo, r.thumbnailUrl)) {
                    PhotoSticker(photo, r.thumbnailUrl, Sizes.tileSticker)
                } else {
                    Text("Kein Vorschaubild", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (r.withoutRecipe) {
                    // Flat on purpose (no tilt, no shadow): a sticker means "proof", this says the opposite.
                    Surface(
                        Modifier.align(Alignment.TopStart).padding(Spacing.xs),
                        shape = Pill,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            "Ohne Rezept",
                            Modifier.heightIn(min = 24.dp).padding(horizontal = 10.dp).wrapContentHeight(Alignment.CenterVertically),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (r.favorite) {
                    Surface(
                        Modifier.align(Alignment.TopEnd).padding(Spacing.xs),
                        shape = Pill,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Icon(Icons.Filled.Favorite, "Favorit", Modifier.padding(6.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Column(Modifier.padding(start = Spacing.sm, end = Spacing.sm, top = 10.dp, bottom = 14.dp)) {
                // Heading breaks + hyphenation at syllables/hyphens instead of cutting a word at an arbitrary letter.
                Text(
                    r.title,
                    style = MaterialTheme.typography.titleMedium.copy(lineBreak = LineBreak.Heading, hyphens = Hyphens.Auto),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (r.pending) "Rezept wird geladen…" else listOfNotNull(r.platform.label, r.totalMinutes?.let { "$it Min" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** An empty sticker slot (dashed circle, as in the empty library) with one spinner: this entry is being loaded. Decorative, the text says it. */
@Composable
private fun PendingSlot() {
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    Box(Modifier.size(Sizes.tileSticker), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 2.dp.toPx()
            drawCircle(
                dashColor, radius = size.minDimension / 2 - w / 2,
                style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))),
            )
        }
        CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SkeletonCard() {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Spacer(Modifier.fillMaxWidth().aspectRatio(4f / 5f))
    }
}

/** Two empty sticker slots waiting to be filled, then the one sentence that explains the app. */
@Composable
private fun EmptyLibrary() {
    val slot = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.padding(top = Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val dash = Stroke(width = 2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())))
            drawCircle(slot, radius = 64.dp.toPx(), center = Offset(size.width * 0.3f, size.height * 0.55f), style = dash)
            drawCircle(slot, radius = 48.dp.toPx(), center = Offset(size.width * 0.75f, size.height * 0.35f), style = dash)
        }
        Text("Noch keine Rezepte", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        Text(
            "Entdecke Kochvideos im Browser und speichere sie mit einem Tipp. " +
                "Oder teile ein Video aus TikTok, Instagram oder YouTube mit Snackable oder füge den Link hier ein. " +
                "Übernommen wird nur, was in der Beschreibung steht.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
