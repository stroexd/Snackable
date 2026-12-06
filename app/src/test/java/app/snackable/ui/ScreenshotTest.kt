package app.snackable.ui

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.snackable.data.Recipe
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `./gradlew recordRoborazziDebug` writes docs/screenshots/<screen>_<light|dark>.png; plain test runs only exercise the flows. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createEmptyComposeRule()

    private fun shoot(
        name: String, vararg recipes: Recipe, photos: List<Long> = emptyList(), land: Boolean = false,
        modes: List<String> = listOf("light", "dark"), fontScale: Float = 1f, navigate: () -> Unit = {},
    ) {
        for (mode in modes) {
            // Orientation before night mode (resource qualifier order); Robolectric swaps width and height for "land".
            RuntimeEnvironment.setQualifiers((if (land) "+land" else "+port") + (if (mode == "dark") "-night" else "-notnight"))
            if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
            clearStore()
            seed(*recipes)
            photos.forEach(::seedPhoto)
            launch()
            rule.waitForText(if (recipes.isEmpty()) "Noch keine Rezepte" else recipes.first().title)
            navigate()
            if (photos.isNotEmpty()) { // decoding runs on IO, which compose-test idling does not see
                val until = System.currentTimeMillis() + 1500
                rule.eventually { System.currentTimeMillis() > until }
            }
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/${name}${if (land) "_land" else ""}_$mode.png")
            closeAll()
        }
    }

    private fun openFeta() {
        rule.onNodeWithText(feta.title).performClick()
        rule.waitForText("Zutaten")
    }

    // Landscape: a phone turned sideways is only ~411 dp tall. Catches layouts that assume portrait height.
    @Test fun libraryLandscape() = shoot("library", feta, dal, nudeln, photos = listOf(dal.id), land = true)
    @Test fun recipeLandscape() = shoot("recipe_photo", feta, dal, nudeln, photos = listOf(feta.id), land = true) { openFeta() }

    @Test fun libraryEmpty() = shoot("library_empty")
    @Test fun libraryFilled() = shoot("library", feta, dal, nudeln, photos = listOf(dal.id))

    @Test fun addIdle() = shoot("add_idle") { rule.onNodeWithContentDescription("Rezept hinzufügen").performClick() }

    @Test fun addError() = shoot("add_error") {
        offline()
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("https://vm.tiktok.com/ZMabc/")
        rule.onNodeWithText("Rezept laden").performClick()
        rule.waitForText("Keine Internetverbindung.")
    }

    @Test fun recipe() = shoot("recipe", feta, dal, nudeln) { openFeta() }

    @Test fun recipePhotoWithSourceLines() = shoot("recipe_photo", feta, dal, nudeln, photos = listOf(feta.id)) {
        openFeta()
        rule.onNodeWithText("Originalzeilen zeigen").performClick()
    }

    @Test fun cook() = shoot("cook", feta, dal, nudeln) {
        openFeta()
        rule.onNodeWithContentDescription("Kochen").performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Schritt 1 von 3").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun cookLandscape() = shoot("cook", feta, dal, nudeln, land = true) {
        openFeta()
        // Short screen: "Kochen" sits in the top bar as a plain button instead of the FAB.
        rule.onNode(hasText("Kochen") and hasClickAction()).performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Schritt 1 von 3").fetchSemanticsNodes().isNotEmpty() }
    }

    // A ~550 character step (DESIGN.md §4.4): no scrolling, split over pages with "Teil 1 von n".
    private val longFeta = feta.copy(steps = listOf(deText(550)) + feta.steps.drop(1))

    @Test fun cookLong() = shoot("cook_long", longFeta, dal, nudeln) {
        openFeta()
        rule.onNodeWithContentDescription("Kochen").performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Schritt 1 von 3, Teil 1 von ", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun cookLongLandscape() = shoot("cook_long", longFeta, dal, nudeln, land = true) {
        openFeta()
        rule.onNode(hasText("Kochen") and hasClickAction()).performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Schritt 1 von 3, Teil 1 von ", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    // 200 % font size: the largest the system offers; the text still never scrolls.
    @Test fun cookLongFont200() = shoot("cook_long_font200", longFeta, dal, nudeln, modes = listOf("light"), fontScale = 2f) {
        openFeta()
        rule.onNodeWithContentDescription("Kochen").performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Schritt 1 von 3, Teil 1 von ", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun cookDone() = shoot("cook_done", feta, dal, nudeln) {
        openFeta()
        rule.onNodeWithContentDescription("Kochen").performClick()
        repeat(2) { rule.onNodeWithText("Weiter").performClick() }
        rule.onNodeWithText("Fertig").performClick()
        rule.waitForText("Guten Appetit!")
    }

    @Test fun cookDoneLandscape() = shoot("cook_done", feta, dal, nudeln, land = true) {
        openFeta()
        rule.onNode(hasText("Kochen") and hasClickAction()).performClick()
        repeat(2) { rule.onNodeWithText("Weiter").performClick() }
        rule.onNodeWithText("Fertig").performClick()
        rule.waitForText("Guten Appetit!")
    }

    @Test fun edit() = shoot("edit", feta, dal, nudeln) {
        openFeta()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Bearbeiten").performClick()
        rule.waitForText("Rezept bearbeiten")
    }
}
