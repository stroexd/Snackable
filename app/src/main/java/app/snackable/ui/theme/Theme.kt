package app.snackable.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Snackable theme. Spec: docs/DESIGN.md.
 * Direction: "Küchenzettel" – warm paper, ink, one herb-green accent, serif recipe names.
 * Dynamic color is deliberately OFF (see DESIGN.md §2.1). Every on-color pair is WCAG AA checked.
 * Rule for screens: use MaterialTheme roles and the tokens below only. No raw hex, no ad-hoc dp/sp.
 */

// ---------- Color ----------

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF2E6A40),            // Rosmarin – the one accent
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8E8CC),
    onPrimaryContainer = Color(0xFF0B3A1C),
    inversePrimary = Color(0xFF96D4A2),
    secondary = Color(0xFF625B4F),          // neutral, not a second accent
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E2D6),
    onSecondaryContainer = Color(0xFF2A261F),
    tertiary = Color(0xFF625B4F),           // = secondary on purpose: one accent only
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E2D6),
    onTertiaryContainer = Color(0xFF2A261F),
    background = Color(0xFFFBF8F2),
    onBackground = Color(0xFF1F1C17),
    surface = Color(0xFFFBF8F2),            // Papier
    onSurface = Color(0xFF1F1C17),          // Tinte
    surfaceVariant = Color(0xFFE8E2D6),
    onSurfaceVariant = Color(0xFF575047),
    surfaceTint = Color(0xFF2E6A40),
    inverseSurface = Color(0xFF34302A),
    inverseOnSurface = Color(0xFFF7F0E6),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF857D71),
    outlineVariant = Color(0xFFD7D0C4),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBF8F2),
    surfaceDim = Color(0xFFDDD8CE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F1E9),
    surfaceContainer = Color(0xFFEFEBE2),
    surfaceContainerHigh = Color(0xFFE9E5DB),
    surfaceContainerHighest = Color(0xFFE4DFD5),
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF96D4A2),
    onPrimary = Color(0xFF00391A),
    primaryContainer = Color(0xFF1C5130),
    onPrimaryContainer = Color(0xFFB4F0BE),
    inversePrimary = Color(0xFF2E6A40),
    secondary = Color(0xFFCFC6B6),
    onSecondary = Color(0xFF353027),
    secondaryContainer = Color(0xFF4A453C),
    onSecondaryContainer = Color(0xFFE8E2D6),
    tertiary = Color(0xFFCFC6B6),
    onTertiary = Color(0xFF353027),
    tertiaryContainer = Color(0xFF4A453C),
    onTertiaryContainer = Color(0xFFE8E2D6),
    background = Color(0xFF16130F),
    onBackground = Color(0xFFECE6DB),
    surface = Color(0xFF16130F),            // warm near-black, never #000
    onSurface = Color(0xFFECE6DB),
    surfaceVariant = Color(0xFF4A453C),
    onSurfaceVariant = Color(0xFFC4BCAF),
    surfaceTint = Color(0xFF96D4A2),
    inverseSurface = Color(0xFFECE6DB),
    inverseOnSurface = Color(0xFF34302A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF8F877B),
    outlineVariant = Color(0xFF4A453C),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3C3832),
    surfaceDim = Color(0xFF16130F),
    surfaceContainerLowest = Color(0xFF110F0C),
    surfaceContainerLow = Color(0xFF1E1B17),
    surfaceContainer = Color(0xFF23201B),
    surfaceContainerHigh = Color(0xFF2D2A24),
    surfaceContainerHighest = Color(0xFF38342D),
)

// ---------- Type ----------
// Serif (Noto Serif on Android) only for recipe names, screen/section titles and the cook-mode step number.
// Everything you operate (body, labels, buttons, fields) stays in the system sans.

private val Serif = FontFamily.Serif
private val Sans = FontFamily.Default

private val SnackableTypography = Typography(
    displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp),
    // Cook-mode step text. Sans for legibility of instructions at 1 m.
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),
    // Buttons: 16 sp instead of M3's 14 sp – kitchen distance, wet fingers.
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
)

/** Ingredient amounts: tabular figures so the right-aligned amount column stays straight while scaling. */
val Typography.ingredientAmount: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")

/** Cook mode: the step instruction. */
val Typography.cookStep: TextStyle
    get() = displaySmall

/** Cook mode: the big step numeral ("3"). */
val Typography.cookStepNumber: TextStyle
    get() = displayLarge.copy(fontFeatureSettings = "tnum")

// ---------- Shape ----------

private val SnackableShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // text-field corners, small badges
    small = RoundedCornerShape(8.dp),        // chips, snackbar
    medium = RoundedCornerShape(12.dp),      // thumbnails, menus
    large = RoundedCornerShape(16.dp),       // recipe cards, FAB, sheets' inner cards
    extraLarge = RoundedCornerShape(28.dp),  // bottom sheets, dialogs
)

// ---------- Spacing & sizes ----------

/** The only spacing values allowed. 4-dp grid. */
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp   // screen gutter (compact), card padding
    val lg = 24.dp   // between sections; cook-mode gutter
    val xl = 32.dp   // above section headings
    val xxl = 48.dp  // empty-state top offset
    val xxxl = 64.dp // bottom inset so the FAB never covers the last row
}

/** Fixed component sizes that are part of the design, not layout guesses. */
object Sizes {
    val minTouch = 48.dp           // every tappable element, no exceptions
    val cookButtonHeight = 72.dp   // cook-mode Zurück/Weiter
    val amountColumnMin = 72.dp    // ingredient amount column (min width, grows with font scale)
    val listThumb = 56.dp          // thumbnail in add-result preview
    val heroHeight = 280.dp        // recipe detail hero image
    val contentMaxWidth = 640.dp   // reading measure on tablets / landscape
}

/** Motion durations (ms). Use with tween(); honour the system animator scale (Compose does by default). */
object Durations {
    const val SHORT = 150   // check-off, icon crossfade
    const val MEDIUM = 250  // amount roll, state change on Add screen
}

// ---------- Theme ----------

/**
 * App theme. Follows the system light/dark setting.
 * Dynamic color (Material You) is intentionally not used – brand palette is tuned for food imagery
 * and the checked/accent semantics; see docs/DESIGN.md.
 */
@Composable
fun SnackableTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = SnackableTypography,
        shapes = SnackableShapes,
        content = content,
    )
}
