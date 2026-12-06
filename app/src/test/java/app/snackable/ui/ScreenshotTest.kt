package app.snackable.ui

import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasSetTextAction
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

    private fun shoot(name: String, vararg recipes: Recipe, photos: List<Long> = emptyList(), navigate: () -> Unit = {}) {
        for (mode in listOf("light", "dark")) {
            RuntimeEnvironment.setQualifiers(if (mode == "dark") "+night" else "+notnight")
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
            rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/${name}_$mode.png")
            closeAll()
        }
    }

    private fun openFeta() {
        rule.onNodeWithText(feta.title).performClick()
        rule.waitForText("Zutaten")
    }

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

    @Test fun edit() = shoot("edit", feta, dal, nudeln) {
        openFeta()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Bearbeiten").performClick()
        rule.waitForText("Rezept bearbeiten")
    }
}
