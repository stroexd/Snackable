package app.snackable.ui

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import app.snackable.MainActivity
import app.snackable.Screen
import app.snackable.SnackableViewModel
import app.snackable.data.Platform
import app.snackable.data.Recipe
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// DESIGN.md §4.4: the step text in cook mode never scrolls. Long steps are split over pages instead.

private const val PROSE = "Den Backofen auf 200 Grad Ober- und Unterhitze vorheizen und ein Blech mit Backpapier auslegen. " +
    "Die Kartoffeln gründlich waschen, trocken tupfen und in etwa zwei Zentimeter große Würfel schneiden. " +
    "Zwiebeln schälen, halbieren und in feine Streifen schneiden, den Knoblauch fein hacken. " +
    "In einer großen Schüssel Olivenöl, Paprikapulver, Salz, Pfeffer und etwas getrockneten Thymian verrühren. " +
    "Kartoffeln, Zwiebeln und Knoblauch dazugeben und alles gut mit den Händen vermengen, bis jedes Stück glänzt. " +
    "Das Gemüse gleichmäßig auf dem Blech verteilen, dabei möglichst nicht übereinander legen, damit es knusprig wird. " +
    "Im heißen Ofen etwa fünfundzwanzig Minuten backen, nach der Hälfte der Zeit einmal mit einem Pfannenwender wenden. " +
    "In der Zwischenzeit den Feta grob zerbröseln und die Petersilie waschen, trocken schütteln und grob hacken. " +
    "Nach Ende der Backzeit den Feta über das Gemüse streuen und weitere fünf Minuten überbacken, bis er leicht gebräunt ist. " +
    "Zum Schluss mit Petersilie, einem Spritzer Zitronensaft und einer Prise grobem Meersalz abschmecken und sofort servieren."

/** About [n] characters of German recipe prose, cut at a word and closed with a full stop. */
fun deText(n: Int): String {
    var s = PROSE
    while (s.length < n) s += " $PROSE"
    s = s.take(n)
    return s.take(s.lastIndexOf(' ')).trimEnd(',', ' ') + "."
}

/** A recipe with a ~550 and a ~800 character step. */
val longSteps = Recipe(
    7, "Ofengemüse mit Feta", 2, 30, emptyList(), listOf(deText(550), deText(800)), emptyList(),
    "https://vm.tiktok.com/ZM7/", Platform.TIKTOK, null, "x", createdAt = 7,
)

private fun String.squeezed() = filterNot { it.isWhitespace() }

/** Opens cook mode for [r] directly; landscape has no FAB, and the way there is not what these tests are about. */
private fun ComposeTestRule.openCook(r: Recipe): ActivityScenario<MainActivity> {
    seed(r)
    val s = launch()
    waitForText(r.title)
    s.onActivity { ViewModelProvider(it)[SnackableViewModel::class.java].open(Screen.Cook(r.id)) }
    eventually { onAllNodes(hasContentDescription("Schritt 1 von ", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    return s
}

private val progressNode = hasContentDescription("Schritt ", substring = true)
private val stepTextNode = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)

private fun ComposeTestRule.progress(): String =
    onNode(progressNode).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

/** The step text on screen: the pager's visible page (a page sliding away would lie outside the window). */
private fun ComposeTestRule.visibleStepText(windowWidth: Int): SemanticsNode =
    onAllNodes(stepTextNode, useUnmergedTree = true).fetchSemanticsNodes()
        .filter { it.boundsInWindow.left >= 0f && it.boundsInWindow.right <= windowWidth + 0.5f }
        .single()

private val SemanticsNode.text get() = config[SemanticsProperties.Text].joinToString("") { it.text }

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement
@Config(sdk = [36])
class CookFitTest(private val name: String, private val qualifiers: String, private val fontScale: Float) {
    companion object {
        private val screens = listOf(
            "hoch 412x915" to "w412dp-h915dp-port-xxhdpi",
            "quer 915x412" to "w915dp-h412dp-land-xxhdpi",
            "klein 360x640" to "w360dp-h640dp-port-xhdpi",
        )

        // Robolectric draws no status or navigation bar. To not be more optimistic than a phone, the same screens
        // again with 72 dp less window height (24 dp status bar + 48 dp three-button navigation).
        private val withBars = listOf(
            "hoch mit Leisten" to "w412dp-h843dp-port-xxhdpi",
            "quer mit Leisten" to "w915dp-h340dp-land-xxhdpi",
            "klein mit Leisten" to "w360dp-h568dp-port-xhdpi",
        )

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases(): List<Array<Any>> =
            screens.flatMap { (n, q) -> listOf(1.0f, 1.3f, 2.0f).map { fs -> arrayOf<Any>("$n fs$fs", q, fs) } } +
                withBars.flatMap { (n, q) -> listOf(1.0f, 2.0f).map { fs -> arrayOf<Any>("$n fs$fs", q, fs) } }
    }

    @get:Rule val rule = createEmptyComposeRule()
    @Before fun setUp() = clearStore()
    @After fun tearDown() = closeAll()

    @Test fun longStepsNeverScrollAndShowEveryWordOnce() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val s = rule.openCook(longSteps)
        var window = Rect.Zero
        s.onActivity { val v = it.window.decorView; window = Rect(0f, 0f, v.width.toFloat(), v.height.toFloat()) }
        assertTrue("$name: window $window", window.height > 0f)

        val seen = longSteps.steps.map { StringBuilder() }
        var pages = 0
        while (true) {
            pages++
            check(pages < 40) { "$name: Weiter never reached Fertig" }
            // Never a scroll container, anywhere in cook mode.
            val scrollers = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange), useUnmergedTree = true)
                .fetchSemanticsNodes()
            assertTrue("$name page $pages: vertically scrollable node $scrollers", scrollers.isEmpty())

            // Progress: "Schritt 2 von 2" or "Schritt 2 von 2, Teil 1 von 3", read out politely after every page turn.
            val progress = rule.progress()
            val m = Regex("Schritt (\\d+) von 2(, Teil (\\d+) von (\\d+))?").matchEntire(progress)
            assertTrue("$name page $pages: progress \"$progress\"", m != null)
            assertEquals(LiveRegionMode.Polite, rule.onNode(progressNode).fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
            val step = m!!.groupValues[1].toInt() - 1

            // The text fits at the size auto-size picked: no clipped lines, inside the window, above the buttons.
            val text = rule.visibleStepText(window.width.toInt())
            assertEquals(LiveRegionMode.Polite, text.config[SemanticsProperties.LiveRegion])
            val layout = mutableListOf<TextLayoutResult>()
            val _ = text.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layout)
            assertFalse("$name page $pages ($progress): text overflows, ${layout.single().lineCount} lines in ${text.size}", layout.single().hasVisualOverflow)
            seen[step].append(' ').append(text.text)

            val forward = rule.onNode(hasText("Weiter") or hasText("Fertig")).fetchSemanticsNode()
            assertInside("$name page $pages: Weiter/Fertig", forward.boundsInWindow, window)
            assertTrue("$name page $pages: text ${text.boundsInWindow} runs into the buttons ${forward.boundsInWindow}", text.boundsInWindow.bottom <= forward.boundsInWindow.top)
            rule.onAllNodesWithText("Zurück").fetchSemanticsNodes().forEach { assertInside("$name page $pages: Zurück", it.boundsInWindow, window) }
            if (forward.config[SemanticsProperties.Text].single().text == "Fertig") break
            rule.onNodeWithText("Weiter").performClick()
        }
        // Every word exactly once, in order: the pages of a step give the step back, up to whitespace.
        longSteps.steps.forEachIndexed { i, st -> assertEquals("$name: Schritt ${i + 1}", st.squeezed(), seen[i].toString().squeezed()) }
    }

    private fun assertInside(what: String, b: Rect, window: Rect) =
        assertTrue("$what $b not fully inside window $window", b.left >= window.left && b.top >= window.top && b.right <= window.right && b.bottom <= window.bottom && !b.isEmpty)
}

/** §4.4.7: turning the phone re-splits the pages, but the reader stays in the same step, on the page with the same first sentence. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-port-xxhdpi", fontScale = 1.3f)
class CookTurnTest {
    @get:Rule val rule = createEmptyComposeRule()
    @Before fun setUp() = clearStore()
    @After fun tearDown() = closeAll()

    private fun visibleText(s: ActivityScenario<MainActivity>): String {
        var w = 0
        s.onActivity { w = it.window.decorView.width }
        return rule.visibleStepText(w).text
    }

    @Test fun turningKeepsStepAndPage() {
        // A long last step: landscape splits it into more pages than portrait, so its last page index does not exist
        // in portrait. Turning back used to restore the pager onto that page and crash (IndexOutOfBounds).
        val r = longSteps.copy(steps = listOf(deText(550), deText(2000)))
        val s = rule.openCook(r)
        rule.onNodeWithText("Weiter").performClick()
        while (rule.onAllNodesWithText("Fertig").fetchSemanticsNodes().isEmpty()) rule.onNodeWithText("Weiter").performClick()
        val parts = Regex("Schritt 2 von 2, Teil (\\d+) von \\1").matchEntire(rule.progress())?.groupValues?.get(1)?.toInt()
        assertTrue("2000 characters are split in portrait at 130 %: ${rule.progress()}", parts != null && parts > 2)

        var before = visibleText(s)
        for (orientation in listOf("+land", "+port")) {
            RuntimeEnvironment.setQualifiers(orientation)
            s.recreate()
            rule.eventually { rule.onAllNodes(progressNode).fetchSemanticsNodes().isNotEmpty() }
            // Still cooking (not back on the recipe), still step 2, on a later page.
            assertTrue("after $orientation: ${rule.progress()}", Regex("Schritt 2 von 2, Teil ([2-9]|\\d\\d) von \\d+").matches(rule.progress()))
            assertTrue(rule.onAllNodesWithText("Zutaten").fetchSemanticsNodes().isEmpty())
            // The page that now shows holds the first words of the page shown before.
            val now = visibleText(s)
            val head = before.squeezed().take(12)
            assertTrue("after $orientation: \"$now\" lacks the start of \"$before\"", now.squeezed().contains(head))
            before = now
        }
    }
}
