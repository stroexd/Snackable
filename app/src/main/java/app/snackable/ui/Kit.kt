package app.snackable.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.ingredientAmount
import app.snackable.ui.theme.snack
import java.io.File

/**
 * System bars plus the camera cutout. In landscape the navigation bar sits at a side and the cutout at the other:
 * content, FABs and bars must stay clear of both (M3 Scaffold places its FAB ignoring side insets).
 */
val SafeBars: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

/** Keeps a floating button off the side navigation bar and the cutout in landscape. */
@Composable
fun Modifier.clearSides(): Modifier = windowInsetsPadding(SafeBars.only(WindowInsetsSides.Horizontal))

/** Landscape phone or split screen: well under a portrait phone's height. Screens trade size for room here. */
@Composable
fun isShortScreen(): Boolean = screenHeight() < Sizes.shortScreen

/** Usable window height in dp. */
@Composable
fun screenHeight(): Dp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }

// "Snack-Sticker" building blocks. Screens use these instead of re-styling M3 parts one by one.

/** The food photo as a round sticker: die-cut edge, soft shadow, a slight tilt. Sits on a pastel tile. */
@Composable
fun PhotoSticker(file: File, url: String?, size: Dp, modifier: Modifier = Modifier, tilt: Float = -4f) {
    val c = MaterialTheme.snack
    Box(
        modifier
            .size(size)
            .rotate(tilt)
            .shadow(6.dp, Pill)
            .clip(Pill)
            .border(3.dp, c.die, Pill),
    ) {
        Thumb(
            file, url,
            Modifier.fillMaxSize().padding(3.dp).clip(Pill).drawWithContent {
                drawContent()
                if (c.photoDim > 0f) drawRect(Color.Black.copy(alpha = c.photoDim))
            },
        )
    }
}

/** An amount that stands word for word in the original: a small tilted sticker. Hand-typed amounts stay plain. */
@Composable
fun AmountSticker(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier.rotate(-2f),
        shape = Pill,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(text, Modifier.padding(horizontal = Spacing.xs, vertical = 2.dp), style = MaterialTheme.typography.ingredientAmount)
    }
}

/** "Steht so im Original": the promise, stuck onto the hero. */
@Composable
fun ProofSticker(modifier: Modifier = Modifier) {
    Surface(modifier.rotate(-3f), shape = Pill, color = MaterialTheme.colorScheme.primary, shadowElevation = 2.dp) {
        Row(
            Modifier.padding(start = 10.dp, end = Spacing.sm, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, Modifier.size(18.dp))
            Text("Steht so im Original", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

/** Input fields: white (dark: card brown) with a fine edge, like the search pill. Shape is set per field (2.4). */
@Composable
fun snackFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)

/** The wordmark: "snackable" with the accent dot. */
@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    val dot = MaterialTheme.colorScheme.primary
    Text(
        buildAnnotatedString {
            append("snackable")
            withStyle(SpanStyle(color = dot)) { append(".") }
        },
        modifier,
        style = MaterialTheme.typography.headlineSmall,
    )
}

/** Decision screens: the actions sit fixed at the bottom, side by side, as pills. They rise with the keyboard. */
@Composable
fun BottomButtons(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().windowInsetsPadding(SafeBars.union(WindowInsets.ime).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content,
    )
}

/**
 * The filled (primary) button of every screen. Disabled, its label is onSurface at 55 % instead of M3's 38 %
 * (3.6:1 light / 4.8:1 dark on the 12 % container, DESIGN.md §2.1): still readable, clearly not active.
 */
@Composable
fun PrimaryButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) =
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)),
        content = content,
    )
