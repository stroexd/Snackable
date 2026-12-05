package app.snackable.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.ui.theme.Spacing

@Composable
fun LibraryScreen(recipes: List<Recipe>?, vm: SnackableViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    val grid = rememberLazyGridState()
    val expanded by remember { derivedStateOf { grid.firstVisibleItemIndex == 0 } }
    val narrow = LocalConfiguration.current.screenWidthDp < 360 || LocalDensity.current.fontScale >= 1.5f
    val cols = if (narrow) 1 else 2

    val shown = recipes?.filter { r ->
        (!favoritesOnly || r.favorite) && (query.isBlank() ||
            r.title.contains(query.trim(), ignoreCase = true) ||
            r.ingredients.any { it.name.contains(query.trim(), ignoreCase = true) })
    }?.sortedByDescending { it.createdAt }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Rezept hinzufügen") },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                expanded = expanded,
                onClick = vm::openAdd,
                // M3 clears the label's semantics inside ExtendedFAB; without this TalkBack only says "Button".
                modifier = Modifier.semantics { contentDescription = "Rezept hinzufügen" },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            state = grid,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = Spacing.md, end = Spacing.md, bottom = Spacing.xxxl * 2),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = Spacing.xs)) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Rezepte durchsuchen") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { vm.open(Screen.Settings) }) {
                                Icon(Icons.Filled.Settings, contentDescription = "Einstellungen")
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                    )
                    if (!recipes.isNullOrEmpty()) {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = { favoritesOnly = !favoritesOnly },
                            label = { Text("Favoriten") },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) },
                            modifier = Modifier.padding(top = Spacing.xs),
                        )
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

@Composable
private fun RecipeCard(r: Recipe, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            Box {
                Thumb(r.thumbnailUrl, Modifier.fillMaxWidth().aspectRatio(4f / 5f)) {
                    Text(
                        r.platform.label,
                        Modifier.align(Alignment.Center),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (r.favorite) {
                    Surface(
                        Modifier.align(Alignment.TopEnd).padding(Spacing.xs),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Icon(Icons.Filled.Star, "Favorit", Modifier.padding(Spacing.xxs), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Column(Modifier.padding(Spacing.sm)) {
                Text(r.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(r.totalMinutes?.let { "$it Min" }, r.platform.label).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SkeletonCard() {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Spacer(Modifier.fillMaxWidth().aspectRatio(4f / 6f))
    }
}

@Composable
private fun EmptyLibrary() {
    Column(Modifier.padding(top = Spacing.xxl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text("Noch keine Rezepte", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Text(
            "Teile ein Kochvideo aus TikTok, Instagram oder YouTube mit Snackable – oder füge den Link hier ein.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(Spacing.xs))
        listOf("1. Im Video auf Teilen tippen", "2. Snackable wählen", "3. Rezept prüfen und speichern").forEach {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
