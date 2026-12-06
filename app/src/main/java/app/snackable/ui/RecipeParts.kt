package app.snackable.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.ingredientAmount
import app.snackable.ui.theme.snack
import app.snackable.ui.theme.sourceQuote
import app.snackable.ui.theme.tile
import java.io.File

// Pieces of the recipe detail screen. RecipeScreen keeps the state and the list; these only draw.

/** Pastel hero in the recipe's own colour; the photo sits on it as a sticker, the proof sticker overlaps its edge. */
@Composable
fun RecipeHero(r: Recipe, photo: File, proven: Int) {
    Box {
        val withPhoto = hasThumb(photo, r.thumbnailUrl)
        // In landscape the full hero would fill the screen: cap it at about half the height.
        val body = minOf(Sizes.heroHeight - Spacing.lg, screenHeight() / 2)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = Spacing.lg, bottomEnd = Spacing.lg))
                .background(MaterialTheme.snack.tile(r.id))
                .statusBarsPadding()
                .height(if (withPhoto) body else Spacing.xxxl + Spacing.md),
            contentAlignment = Alignment.BottomCenter,
        ) {
            if (withPhoto) {
                PhotoSticker(photo, r.thumbnailUrl, minOf(Sizes.heroSticker, body - Spacing.xxl), Modifier.padding(bottom = Spacing.md), tilt = -6f)
            }
        }
        if (proven > 0) ProofSticker(Modifier.align(Alignment.BottomEnd).padding(end = Spacing.md).offset(y = Spacing.sm))
    }
}

/** Title, then "TikTok · 25 Min · 5 von 6 Zutaten belegt", then tags. */
@Composable
fun RecipeHeader(r: Recipe, proven: Int) {
    Column(Modifier.padding(start = Spacing.md, end = Spacing.md, top = Spacing.lg + Spacing.xxs)) {
        Text(r.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        Text(
            listOfNotNull(
                r.platform.label,
                r.totalMinutes?.let { "$it Min" },
                if (proven > 0) "$proven von ${r.ingredients.size} Zutaten belegt" else null,
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (r.tags.isNotEmpty()) {
            Text(r.tags.joinToString(" ") { "#$it" }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One pill holding two round buttons and the count. */
@Composable
fun ServingsStepper(servings: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    val step = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    Surface(shape = Pill, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = onMinus, enabled = servings > 1, colors = step) {
                Text("−", Modifier.semantics { contentDescription = "Eine Portion weniger" }, style = MaterialTheme.typography.titleMedium)
            }
            Text("$servings Portionen", Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleSmall)
            FilledTonalIconButton(onClick = onPlus, colors = step) {
                Text("+", Modifier.semantics { contentDescription = "Eine Portion mehr" }, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * Checkbox · amount · name. Amounts that stand verbatim in the original are stickers; when the recipe carries source
 * lines at all ([markHandAdded]), the others say "von Hand ergänzt". Checking fades the row; scaling rolls the amount.
 */
@Composable
fun IngredientRow(
    ing: Ingredient,
    amount: String,
    growing: Boolean,
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
    markHandAdded: Boolean,
    showSource: Boolean,
    platform: Platform,
) {
    val fade by animateFloatAsState(if (checked) 0.5f else 1f, tween(Durations.SHORT), label = "check")
    val verbatim = ing.sourceLine.isNotBlank()
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.minTouch)
                .toggleable(checked, role = Role.Checkbox, onValueChange = onCheck)
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            AnimatedContent(
                targetState = amount,
                transitionSpec = {
                    (slideInVertically(tween(Durations.MEDIUM)) { if (growing) it else -it }) togetherWith
                        (slideOutVertically(tween(Durations.MEDIUM)) { if (growing) -it else it })
                },
                label = "amount",
                modifier = Modifier.alpha(fade),
            ) { shown ->
                Box(Modifier.widthIn(min = Sizes.amountColumnMin).padding(start = Spacing.xs)) {
                    when {
                        shown.isBlank() -> {}
                        verbatim -> AmountSticker(shown)
                        else -> Text(
                            shown,
                            Modifier.padding(start = Spacing.xs),
                            style = MaterialTheme.typography.ingredientAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(Modifier.padding(start = Spacing.sm, top = Spacing.xxs, bottom = Spacing.xxs), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    ing.name,
                    Modifier.weight(1f, fill = false).alpha(fade),
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (checked) TextDecoration.LineThrough else null,
                )
                if (!verbatim && markHandAdded) {
                    Text(
                        "von Hand ergänzt",
                        Modifier.padding(start = Spacing.xs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showSource && verbatim) SourceQuote(ing.sourceLine, platform)
    }
}

/** The original line under its ingredient row, aligned with the name (gutter + checkbox + amount column + gap). */
@Composable
private fun SourceQuote(line: String, platform: Platform) {
    Surface(
        Modifier.padding(start = Spacing.md + Spacing.lg + Sizes.amountColumnMin + Spacing.sm, end = Spacing.md, bottom = Spacing.xs),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)) {
            Text("„$line“", style = MaterialTheme.typography.sourceQuote)
            Text("Originalzeile aus ${platform.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
