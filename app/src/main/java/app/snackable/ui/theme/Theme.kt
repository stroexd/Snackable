package app.snackable.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.snackable.R

/*
 * Snackable theme. Spec: docs/DESIGN.md.
 * Direction: "Snack-Sticker" – warm cream, one tomato accent, food photos as round stickers on pastel tiles,
 * amounts that stand verbatim in the original as little stickers.
 * Dynamic color is deliberately OFF (see DESIGN.md §2.1). Every on-color pair is WCAG AA checked.
 * Shape rules: everything you tap is a pill, everything that holds content has 24-dp corners.
 * Rule for screens: use MaterialTheme roles and the tokens below only. No raw hex, no ad-hoc dp/sp.
 */

// ---------- Color ----------

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFFD03812),            // Tomate – the one accent (white on it 4.9:1, it on cream 4.7:1)
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBE6D9),
    onPrimaryContainer = Color(0xFF23160F),
    inversePrimary = Color(0xFFFF7A55),
    secondary = Color(0xFF6B5547),          // neutral, not a second accent
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBE6D9), // tonal buttons, selected chips
    onSecondaryContainer = Color(0xFF23160F),
    tertiary = Color(0xFF6B5547),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBE6D9),
    onTertiaryContainer = Color(0xFF23160F),
    background = Color(0xFFFFF8F1),
    onBackground = Color(0xFF23160F),
    surface = Color(0xFFFFF8F1),            // Creme
    onSurface = Color(0xFF23160F),
    surfaceVariant = Color(0xFFFBE6D9),
    onSurfaceVariant = Color(0xFF6B5547),   // 6.6:1 on cream
    surfaceTint = Color(0xFFD03812),
    inverseSurface = Color(0xFF3A2A21),
    inverseOnSurface = Color(0xFFFFF1E8),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8C7566),
    outlineVariant = Color(0xFFEEDFD2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFF8F1),
    surfaceDim = Color(0xFFEBDDD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF), // cards: white on cream
    surfaceContainer = Color(0xFFFFF1E6),
    surfaceContainerHigh = Color(0xFFFBE9DD),
    surfaceContainerHighest = Color(0xFFF6E1D3),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF7A55),
    onPrimary = Color(0xFF2A0E04),          // 7.0:1
    primaryContainer = Color(0xFF3A2A21),
    onPrimaryContainer = Color(0xFFF7EDE6),
    inversePrimary = Color(0xFFD03812),
    secondary = Color(0xFFC2AE9F),
    onSecondary = Color(0xFF2A1C14),
    secondaryContainer = Color(0xFF3A2A21),
    onSecondaryContainer = Color(0xFFF7EDE6),
    tertiary = Color(0xFFC2AE9F),
    onTertiary = Color(0xFF2A1C14),
    tertiaryContainer = Color(0xFF3A2A21),
    onTertiaryContainer = Color(0xFFF7EDE6),
    background = Color(0xFF17110D),
    onBackground = Color(0xFFF7EDE6),
    surface = Color(0xFF17110D),            // warm near-black, never #000
    onSurface = Color(0xFFF7EDE6),
    surfaceVariant = Color(0xFF3A2A21),
    onSurfaceVariant = Color(0xFFC2AE9F),   // 8.8:1
    surfaceTint = Color(0xFFFF7A55),
    inverseSurface = Color(0xFFF7EDE6),
    inverseOnSurface = Color(0xFF2A1C14),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF8F7B6D),
    outlineVariant = Color(0xFF3A2C24),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A2C24),
    surfaceDim = Color(0xFF17110D),
    surfaceContainerLowest = Color(0xFF120D0A),
    surfaceContainerLow = Color(0xFF241B16), // cards
    surfaceContainer = Color(0xFF2A201A),
    surfaceContainerHigh = Color(0xFF32261F),
    surfaceContainerHighest = Color(0xFF3A2C24),
)

/**
 * What M3 roles don't cover: the six pastel tiles behind food stickers (picked per recipe, stable),
 * the sticker's die-cut edge, the cook-mode background, the Snack-Feed stage (`stage`, the same dark in light and dark: it is the video's screen) and how much photos are dimmed in dark mode. Dark tiles are the same hues, deep and muted – not grey.
 */
@Immutable
data class SnackColors(val tiles: List<Color>, val die: Color, val cook: Color, val photoDim: Float, val stage: Color = Color(0xFF17110D))

private val LightSnack = SnackColors(
    tiles = listOf(0xFFFFE0CF, 0xFFD8E7FF, 0xFFFFEDB8, 0xFFD5EFCB, 0xFFFFD9D9, 0xFFE9E2F5).map(::Color),
    die = Color(0xFFFFFFFF),
    cook = Color(0xFFFFEDB8),
    photoDim = 0f,
)
private val DarkSnack = SnackColors(
    tiles = listOf(0xFF3A2721, 0xFF1E2737, 0xFF2F2718, 0xFF1D2B21, 0xFF382024, 0xFF282433).map(::Color),
    die = Color(0xFFE6D9CE),
    cook = Color(0xFF2F2718),
    photoDim = 0.14f, // photos glow on dark; a light veil keeps them from shouting
)

private val LocalSnackColors = staticCompositionLocalOf { LightSnack }

/** Snackable's extra colors; read like MaterialTheme.colorScheme. */
val MaterialTheme.snack: SnackColors
    @Composable @ReadOnlyComposable get() = LocalSnackColors.current

/** Stable pastel for a recipe: the same recipe keeps its colour everywhere (tile, hero, add preview). */
fun SnackColors.tile(id: Long): Color = tiles[Math.floorMod(id, tiles.size.toLong()).toInt()]

// ---------- Type ----------
// Unbounded (OFL, bundled, Latin subset) only for the wordmark, recipe titles, section titles and the cook-mode numeral.
// Everything you read at length or operate stays in Instrument Sans (OFL, bundled).

private val Display = FontFamily(
    Font(R.font.unbounded_bold, FontWeight.Bold),
    Font(R.font.unbounded_extrabold, FontWeight.ExtraBold),
)
private val Sans = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold),
)

private val SnackableTypography = Typography(
    // Cook-mode numeral.
    displayLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 96.sp, lineHeight = 96.sp, letterSpacing = (-3).sp),
    displayMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 45.sp, lineHeight = 52.sp),
    // Cook-mode step text. Sans for legibility of instructions at 1 m.
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
    // Recipe title on the detail screen, empty-state heading.
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.6).sp),
    // Wordmark.
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.7).sp),
    // Section titles ("Zutaten"), screen titles, add-preview title.
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = (-0.3).sp),
    // Recipe name on a library tile.
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    // Buttons: 16 sp instead of M3's 14 sp – kitchen distance, wet fingers.
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
)

/** Ingredient amounts: tabular figures so the amount column stays straight while scaling. */
val Typography.ingredientAmount: TextStyle
    get() = bodyLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

/** The original line, quoted verbatim. */
val Typography.sourceQuote: TextStyle
    get() = bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp)

/**
 * Cook mode: the step instruction. Set at [Sizes.cookStepMax] and shrunk down to [Sizes.cookStepMin] to fit;
 * the line height is relative so it shrinks along. Hyphenation and paragraph breaking keep the right edge calm.
 */
val Typography.cookStep: TextStyle
    get() = displaySmall.copy(lineHeight = 1.333.em, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph)

/** Cook mode: the big step numeral ("3"). */
val Typography.cookStepNumber: TextStyle
    get() = displayLarge.copy(fontFeatureSettings = "tnum")

// ---------- Shape ----------
// Rule 1: everything tappable is a pill (buttons, chips, FAB, steppers – use [Pill]).
// Rule 2: everything that holds content has 24-dp corners (cards, tiles, quotes, menus).

val Pill = CircleShape

private val SnackableShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),   // filled text fields (edit form): top corners only
    small = CircleShape,                     // chips, snackbar
    medium = RoundedCornerShape(24.dp),      // menus, thumbnails, quotes
    large = RoundedCornerShape(24.dp),       // recipe tiles, cards
    extraLarge = RoundedCornerShape(28.dp),  // dialogs (M3 default)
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
    val editSticker = 72.dp        // photo sticker in the edit form
    val heroHeight = 300.dp        // recipe detail: pastel hero with the photo sticker
    val heroSticker = 232.dp       // photo sticker in the hero
    val tileSticker = 136.dp       // photo sticker on a library tile
    val tileArt = 156.dp           // pastel area of a library tile
    val tileMinWidth = 160.dp      // library grid: adaptive columns, never narrower tiles
    val shortScreen = 480.dp       // below this height (landscape phone) screens switch to their compact layout
    val buttonHeight = 56.dp       // bottom button groups, extended FAB
    val feedButton = 48.dp         // Snack-Feed: "Rezept speichern" (48, not 56: every 8 dp cost the player 4.5 dp of width)
    val feedRail = 320.dp          // Snack-Feed in landscape: column next to the stage
    val contentMaxWidth = 640.dp   // reading measure on tablets / landscape
    val cookRail = 176.dp          // cook mode in landscape: left column with close, numeral and progress
    val cookStepMax = 30.sp        // cook-mode step text: largest size ...
    val cookStepMin = 24.sp        // ... and smallest (x-height ~1.9 mm, readable from the stove); below this it splits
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
    CompositionLocalProvider(LocalSnackColors provides if (darkTheme) DarkSnack else LightSnack) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = SnackableTypography,
            shapes = SnackableShapes,
            content = content,
        )
    }
}
