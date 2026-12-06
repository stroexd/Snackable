package app.snackable.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.ingredientAmount
import app.snackable.ui.theme.snack
import java.io.File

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
fun AmountSticker(text: String, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Surface(
        modifier.rotate(-2f),
        shape = Pill,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = alpha),
        contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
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

/** Decision screens: the actions sit fixed at the bottom, side by side, as pills. */
@Composable
fun BottomButtons(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content,
    )
}
