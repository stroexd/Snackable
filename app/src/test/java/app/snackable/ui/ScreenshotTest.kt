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
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import app.snackable.Loaded
import app.snackable.SnackableApp
import app.snackable.data.Platform
import kotlinx.coroutines.CompletableDeferred
import app.snackable.data.Recipe
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import org.junit.After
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
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    @get:Rule val rule = createEmptyComposeRule()

    // A failed shot must not leave its activity open: the next test would talk to it ("Unknown activity").
    @After fun tearDown() {
        rule.mainClock.autoAdvance = true
        closeAll()
    }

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
            // A quick-saved recipe stays "lädt" in the shot: the store's resume at start must not really fetch.
            (RuntimeEnvironment.getApplication() as SnackableApp).store.loader = { CompletableDeferred<Loaded>().await() }
            launch()
            rule.waitForText(if (recipes.isEmpty()) "Noch keine Rezepte" else recipes.first().title)
            navigate()
            if (photos.isNotEmpty()) { // decoding runs on IO, which compose-test idling does not see
                val until = System.currentTimeMillis() + 1500
                rule.eventually { System.currentTimeMillis() > until }
            }
            rule.waitForIdle()
            rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/${name}${if (land) "_land" else ""}_$mode.png")
            rule.mainClock.autoAdvance = true // fillDone holds the clock to catch the snackbar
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
    @Test fun libraryFont200() = shoot("library_font200", feta, dal, nudeln, modes = listOf("light"), fontScale = 2f)

    // Sprint 7 (DESIGN.md §4.1, §4.3): quick-saved entries. "lädt" = pending; "Ohne Rezept" = erdnuss (derived, with photo).
    private val loading = Recipe(
        id = 9, title = "TikTok-Video", servings = null, totalMinutes = null, ingredients = emptyList(), steps = emptyList(), tags = emptyList(),
        sourceUrl = "https://www.tiktok.com/@koch/video/7234567890123456789", platform = Platform.TIKTOK, thumbnailUrl = null,
        rawText = "", createdAt = 9, videoKey = "tiktok:7234567890123456789", pending = true, loadAttempts = 1,
    )

    @Test fun libraryPending() = shoot("library_pending", loading, erdnuss, feta, dal, nudeln, photos = listOf(erdnuss.id))
    @Test fun libraryPendingLandscape() = shoot("library_pending", loading, erdnuss, feta, dal, nudeln, photos = listOf(erdnuss.id), land = true)
    @Test fun recipeLoading() = shoot("recipe_loading", loading, feta) { rule.onNodeWithText("TikTok-Video").performClick(); rule.waitForText("Rezept wird geladen…") }
    @Test fun recipeLoadingLandscape() = shoot("recipe_loading", loading, feta, land = true) { rule.onNodeWithText("TikTok-Video").performClick(); rule.waitForText("Rezept wird geladen…") }

    private fun openDiscover() {
        rule.onNodeWithText("Entdecken").performClick()
        rule.waitForText("So geht’s")
    }
    @Test fun discover() = shoot("discover", feta) { openDiscover() }
    @Test fun discoverLandscape() = shoot("discover", feta, land = true) { openDiscover() }
    @Test fun discoverFont200() = shoot("discover_font200", feta, modes = listOf("light"), fontScale = 2f) { openDiscover() }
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

    // ---------- Sprint 6: "Rezepttext einfügen" (DESIGN.md §4.2a, §4.3) ----------

    private val erdnuss = Recipe(
        4, "Scharfe Erdnuss-Nudeln", null, null, emptyList(), emptyList(), emptyList(), "https://www.instagram.com/reel/abc/",
        Platform.INSTAGRAM, null, "Scharfe Erdnuss-Nudeln 🥜 Rezept im Video!", createdAt = 4,
    )
    private val erdnussText = """
        Für 2 Portionen, fertig in 15 Minuten.
        Zutaten:
        250 g Mie-Nudeln
        3 EL Erdnussbutter
        2 EL Sojasoße
        1 EL Chiliöl
        1 Zehe Knoblauch
        2 Frühlingszwiebeln
        1 TL Ahornsirup
        1 Limette
        Zubereitung:
        1. Nudeln nach Packungsanweisung kochen.
        2. Erdnussbutter, Sojasoße, Chiliöl und Ahornsirup verrühren.
        3. Knoblauch fein hacken und unterrühren.
        4. Nudeln abgießen und mit der Soße mischen.
        5. Frühlingszwiebeln in Ringe schneiden und darüber streuen.
        6. Mit Limette servieren.
    """.trimIndent()
    private val noRecipeText = "Sooo lecker!! Das Rezept kommt morgen in die Story, folgt mir, damit ihr es nicht verpasst #pasta #foodtok #einfach"
    private val fetaNoSteps = feta.copy(steps = emptyList())
    private val fetaNoIngredients = feta.copy(ingredients = emptyList())
    private val fetaSteps = """
        Zubereitung:
        1. Feta und Kirschtomaten in eine Auflaufform geben und mit Olivenöl beträufeln.
        2. Bei 200 °C etwa 25 Minuten im Ofen backen.
        3. In der Zeit die Pasta in Salzwasser bissfest kochen.
        4. Feta und Tomaten zerdrücken und verrühren.
        5. Die Pasta untermischen.
        6. Mit Basilikum servieren.
    """.trimIndent()

    private fun openTitle(title: String) {
        rule.onNodeWithText(title).performClick()
        rule.eventually { rule.onAllNodesWithContentDescription("Weitere Optionen").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun openFill(title: String) {
        openTitle(title)
        // Landscape, empty recipe: the entry sits in the top bar too (DESIGN.md §4.3), so take the first one.
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Rezepttext einfügen") and hasClickAction())
        rule.onAllNodes(hasText("Rezepttext einfügen") and hasClickAction())[0].performClick()
        rule.waitForText("Rezept erkennen")
    }

    private fun pasteAndRecognise(text: String) {
        rule.onNode(hasSetTextAction()).performTextInput(text)
        rule.onNodeWithText("Rezept erkennen").performClick()
    }

    @Test fun recipeEmpty() = shoot("recipe_empty", erdnuss, feta, photos = listOf(erdnuss.id)) { openTitle(erdnuss.title) }
    @Test fun recipeEmptyLandscape() = shoot("recipe_empty", erdnuss, feta, photos = listOf(erdnuss.id), land = true) { openTitle(erdnuss.title) }

    @Test fun recipeNoSteps() = shoot("recipe_no_steps", fetaNoSteps) {
        openTitle(feta.title)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Schritte selbst eintragen"))
    }
    @Test fun recipeNoStepsLandscape() = shoot("recipe_no_steps", fetaNoSteps, land = true, modes = listOf("light")) {
        openTitle(feta.title)
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Schritte selbst eintragen"))
    }

    @Test fun recipeNoIngredients() = shoot("recipe_no_ingredients", fetaNoIngredients) { openTitle(feta.title) }

    @Test fun fillInput() = shoot("fill_input", erdnuss, photos = listOf(erdnuss.id)) { openFill(erdnuss.title) }
    @Test fun fillInputLandscape() = shoot("fill_input", erdnuss, land = true) { openFill(erdnuss.title) }

    @Test fun fillError() = shoot("fill_error", erdnuss) {
        offline()
        openFill(erdnuss.title)
        pasteAndRecognise(noRecipeText)
        rule.waitForText("Im Text steht kein Rezept.")
    }
    @Test fun fillErrorLandscape() = shoot("fill_error", erdnuss, land = true, modes = listOf("light")) {
        offline()
        openFill(erdnuss.title)
        pasteAndRecognise(noRecipeText)
        rule.waitForText("Im Text steht kein Rezept.")
    }

    @Test fun fillPreviewBoth() = shoot("fill_preview_both", erdnuss, photos = listOf(erdnuss.id)) {
        offline()
        openFill(erdnuss.title)
        pasteAndRecognise(erdnussText)
        rule.waitForText("Das wird ergänzt")
    }
    @Test fun fillPreviewBothLandscape() = shoot("fill_preview_both", erdnuss, photos = listOf(erdnuss.id), land = true) {
        offline()
        openFill(erdnuss.title)
        pasteAndRecognise(erdnussText)
        rule.waitForText("Das wird ergänzt")
    }

    @Test fun fillPreviewSteps() = shoot("fill_preview_steps", fetaNoSteps) {
        offline()
        openFill(feta.title)
        pasteAndRecognise(fetaSteps)
        rule.waitForText("Das wird ergänzt")
    }

    // After "Übernehmen": the snackbar above the "Kochen" FAB. Robolectric's clock would run its 4 s at once, so hold it.
    @Test fun fillDone() = shoot("fill_done", erdnuss, photos = listOf(erdnuss.id)) {
        offline()
        openFill(erdnuss.title)
        pasteAndRecognise(erdnussText)
        rule.waitForText("Das wird ergänzt")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Übernehmen").performClick()
        var n = 0
        while (rule.onAllNodesWithText("8 Zutaten und 6 Schritte ergänzt").fetchSemanticsNodes().isEmpty() && n++ < 200) rule.mainClock.advanceTimeBy(16)
        check(n < 200) { "snackbar never shown" }
        rule.mainClock.advanceTimeBy(400) // past the screen transition and the snackbar's fade-in, well before its 4 s
        rule.onNodeWithText("8 Zutaten und 6 Schritte ergänzt").assertExists()
    }

    // Add → Manuell (Sprint 6): "Original öffnen" for every platform, buttons fixed at the bottom.
    @Test fun addManual() = shoot("add_manual") {
        offline()
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("https://vm.tiktok.com/ZMabc/")
        rule.onNodeWithText("Rezept laden").performClick()
        rule.waitForText("Keine Internetverbindung.")
        rule.onNodeWithText("Beschreibung manuell einfügen").performClick()
        rule.waitForText("Original öffnen")
    }
}
