package app.snackable.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import app.snackable.data.Recipe
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * "Rezepttext einfügen" (US10, DESIGN.md §4.2a) end to end on the real activity and store: only what is missing is
 * filled, cancelling changes nothing, and what was stored survives a restart. Offline: pasted text never needs the net.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FillFlowsTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() {
        clearStore()
        offline()
    }

    @After fun tearDown() = closeAll()

    private val bare = nudeln.copy(ingredients = emptyList(), steps = emptyList(), servings = null, favorite = true, tags = listOf("pasta"))
    private val noSteps = feta.copy(steps = emptyList(), totalMinutes = null)
    private val noIngredients = feta.copy(ingredients = emptyList())

    private val full = "Zutaten:\n250 g Spaghetti\n2 Zehen Knoblauch\nZubereitung:\n1. Alles kochen."
    private val ingredientsOnly = "Zutaten:\n250 g Spaghetti\n2 Zehen Knoblauch"
    private val stepsOnly = "Zubereitung:\n1. Nudeln kochen.\n2. Knoblauch anbraten.\n3. Alles mischen."
    /** Other ingredients than feta's, plus steps: only the steps may be taken. */
    private val otherIngredientsAndSteps = "Zutaten:\n500 g Kartoffeln\n1 Zwiebel\nZubereitung:\n1. Kartoffeln kochen.\n2. Zwiebel braten."
    private val noRecipe = "Hallo! Schönes Video, danke fürs Teilen."

    private fun open(r: Recipe) {
        seed(r, dal)
        launch()
        rule.waitForText(r.title)
        rule.onNodeWithText(r.title).performClick()
        rule.waitForText(if (r.ingredients.isEmpty() && r.steps.isEmpty()) "Kein Rezept erkannt." else "Zubereitung")
    }

    private fun paste(text: String) {
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performScrollTo().performClick()
        rule.waitForText("Rezept erkennen")
        rule.onNode(hasSetTextAction()).performTextInput(text)
        rule.onNodeWithText("Rezept erkennen").performClick()
    }

    private fun mine(id: Long) = stored().single { it.id == id }

    @Test fun bothMissingFillsBothAndKeepsTheRest() {
        open(bare)
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performClick()
        rule.onNodeWithText("In „Knoblauch-Nudeln“ fehlen Zutaten und Schritte. Kopiere sie aus dem Original und füge sie hier ein.").assertIsDisplayed()
        rule.onNodeWithText("Original öffnen").assertIsDisplayed()
        rule.onNodeWithText("Rezept erkennen").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("   \n ")
        rule.onNodeWithText("Rezept erkennen").assertIsNotEnabled() // only whitespace
        rule.onNode(hasSetTextAction()).performTextReplacement(full)
        rule.onNodeWithText("Rezept erkennen").assertIsEnabled().performClick()
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("2 Zutaten · 1 Schritt").assertIsDisplayed()
        rule.onNodeWithText("Mit Sticker markiert ist, was wörtlich in deinem Text steht.").assertIsDisplayed()
        rule.onNodeWithText("Titel, Foto und Link bleiben. Dein Text kommt zum Originaltext dazu.").assertIsDisplayed()
        rule.onNodeWithText("Übernehmen").performClick()
        rule.waitForText("Alles kochen.")
        rule.eventually { mine(bare.id).steps.isNotEmpty() }
        val r = mine(bare.id)
        assertEquals(
            bare.copy(
                ingredients = r.ingredients, steps = listOf("Alles kochen."),
                rawText = "Rohtext Knoblauch-Nudeln\n\n$full",
            ),
            r,
        )
        assertEquals(listOf("250 g Spaghetti", "2 Zehen Knoblauch"), r.ingredients.map { it.sourceLine })
        assertEquals(dal, mine(dal.id)) // the other recipe is untouched
        // Nothing missing any more: the entry is gone, cooking is possible.
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(0)
        rule.onAllNodesWithText("Kein Rezept erkannt.").assertCountEquals(0)
        rule.onNodeWithContentDescription("Kochen").assertIsDisplayed()
    }

    @Test fun onlyStepsMissingTakesOnlySteps() {
        open(noSteps)
        rule.onNodeWithText("Keine Schritte erkannt.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Schritte selbst eintragen").assertIsDisplayed()
        rule.onNodeWithContentDescription("Kochen").assertDoesNotExist() // no steps, nothing to cook
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performScrollTo().performClick()
        rule.onNodeWithText("In „Cremige Feta-Pasta“ fehlen die Schritte. Kopiere sie aus dem Original und füge sie hier ein.").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput(otherIngredientsAndSteps)
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("2 Schritte werden ergänzt, Zutaten bleiben").assertIsDisplayed()
        rule.onNodeWithText("Deine 4 Zutaten bleiben, wie sie sind – Zutaten aus dem Text werden nicht übernommen.").assertIsDisplayed()
        rule.onNodeWithText("Kartoffeln kochen.").assertIsDisplayed()
        rule.onNodeWithText("Übernehmen").performClick()
        rule.waitForText("Zwiebel braten.")
        rule.eventually { mine(noSteps.id).steps.isNotEmpty() }
        val r = mine(noSteps.id)
        assertEquals(feta.ingredients, r.ingredients) // exactly as before, the text's potatoes and onion are not taken
        assertEquals(listOf("Kartoffeln kochen.", "Zwiebel braten."), r.steps)
        assertEquals(noSteps.copy(steps = r.steps, rawText = "Rohtext Cremige Feta-Pasta\n\n$otherIngredientsAndSteps"), r)
        rule.onAllNodesWithText("Kartoffeln").assertCountEquals(0)
        rule.onNodeWithContentDescription("Kochen").assertIsDisplayed()
    }

    @Test fun onlyIngredientsMissingTakesOnlyIngredients() {
        open(noIngredients)
        rule.onNodeWithText("Keine Zutaten erkannt.").assertIsDisplayed()
        rule.onAllNodesWithText("2 Portionen").assertCountEquals(0) // nothing to scale: no stepper
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performClick()
        rule.onNodeWithText("In „Cremige Feta-Pasta“ fehlen die Zutaten. Kopiere sie aus dem Original und füge sie hier ein.").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput(otherIngredientsAndSteps)
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("2 Zutaten werden ergänzt, Schritte bleiben").assertIsDisplayed()
        rule.onNodeWithText("Deine 3 Schritte bleiben, wie sie sind – Schritte aus dem Text werden nicht übernommen.").assertIsDisplayed()
        rule.onNodeWithText("Übernehmen").performClick()
        rule.waitForText("Zutaten")
        rule.eventually { mine(noIngredients.id).ingredients.isNotEmpty() }
        val r = mine(noIngredients.id)
        assertEquals(feta.steps, r.steps)
        assertEquals(listOf("Kartoffeln", "Zwiebel"), r.ingredients.map { it.name })
        assertEquals(noIngredients.copy(ingredients = r.ingredients, rawText = "Rohtext Cremige Feta-Pasta\n\n$otherIngredientsAndSteps"), r)
    }

    @Test fun textWithoutTheMissingStepsChangesNothing() {
        open(noSteps)
        paste(ingredientsOnly)
        rule.waitForText("Im Text stehen keine Schritte.")
        rule.onNodeWithText("Deine Zutaten bleiben, wie sie sind. Füge einen Text mit der Zubereitung ein.", substring = true).assertIsDisplayed()
        rule.onNode(hasSetTextAction() and hasText(ingredientsOnly)).assertIsDisplayed() // the text stays in the field
        assertEquals(listOf(noSteps, dal), stored())
        // The panel goes as soon as the text changes; the intro comes back.
        rule.onNode(hasSetTextAction()).performTextReplacement("$ingredientsOnly\n")
        rule.onAllNodesWithText("Im Text stehen keine Schritte.").assertCountEquals(0)
        rule.onNodeWithText("fehlen die Schritte", substring = true).assertIsDisplayed()
        rule.onNodeWithContentDescription("Schließen").performClick()
        rule.waitForText("Keine Schritte erkannt.")
        assertEquals(listOf(noSteps, dal), stored())
    }

    @Test fun textWithoutTheMissingIngredientsChangesNothing() {
        open(noIngredients)
        paste(stepsOnly)
        rule.waitForText("Im Text stehen keine Zutaten.")
        rule.onNodeWithText("Deine Schritte bleiben, wie sie sind. Füge einen Text mit den Zutaten ein.", substring = true).assertIsDisplayed()
        assertEquals(listOf(noIngredients, dal), stored())
    }

    @Test fun textWithoutRecipe() {
        open(bare)
        paste(noRecipe)
        rule.waitForText("Im Text steht kein Rezept.")
        rule.onNodeWithText("Am Rezept hat sich nichts geändert.", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Rezept erkennen").assertIsEnabled() // the text is still there, try again
        assertEquals(listOf(bare, dal), stored())
    }

    @Test fun closeIconAndBackChangeNothing() {
        open(bare)
        // Close from the preview: the most that can be lost.
        paste(full)
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithContentDescription("Schließen").performClick()
        rule.waitForText("Kein Rezept erkannt.")
        assertEquals(listOf(bare, dal), stored())
        // System back from the preview.
        paste(full)
        rule.waitForText("Das wird ergänzt")
        launched.last().onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForText("Kein Rezept erkannt.")
        assertEquals(listOf(bare, dal), stored())
        // System back while typing; reopening starts with an empty field.
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performClick()
        rule.onNode(hasSetTextAction()).performTextInput(full)
        launched.last().onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForText("Kein Rezept erkannt.")
        assertEquals(listOf(bare, dal), stored())
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performClick()
        rule.onNodeWithText("Rezept erkennen").assertIsNotEnabled()
        rule.onAllNodesWithText(full).assertCountEquals(0)
        // Back again lands on the recipe, then the library: Fill was one stack entry.
        launched.last().onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForText("Kein Rezept erkannt.")
        launched.last().onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForText("Rezepte und Zutaten durchsuchen")
        assertEquals(listOf(bare, dal), stored())
    }

    @Test fun changeTextKeepsTheText() {
        open(bare)
        paste(full)
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("Text ändern").performClick()
        rule.waitForText("Rezepttext einfügen")
        rule.onNode(hasSetTextAction() and hasText(full)).assertIsDisplayed()
        assertEquals(listOf(bare, dal), stored())
        // Changed text: the preview and what is stored follow the new text, not the first one.
        rule.onNode(hasSetTextAction()).performTextReplacement(otherIngredientsAndSteps)
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("2 Zutaten · 2 Schritte")
        rule.onNodeWithText("Übernehmen").performClick()
        rule.eventually { mine(bare.id).steps.isNotEmpty() }
        assertEquals(listOf("Kartoffeln", "Zwiebel"), mine(bare.id).ingredients.map { it.name })
        assertEquals("Rohtext Knoblauch-Nudeln\n\n$otherIngredientsAndSteps", mine(bare.id).rawText)
    }

    @Test fun previewNamesOnlyWhatTheTextHas() {
        // Both missing, the text only has ingredients: no "0 Schritte" anywhere.
        open(bare)
        paste(ingredientsOnly)
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("2 Zutaten").assertIsDisplayed()
        rule.onAllNodesWithText("Schritt", substring = true).assertCountEquals(0)
    }

    @Test fun twiceInARowFillsWhatIsStillMissing() {
        open(bare)
        // First paste only brings ingredients …
        paste(ingredientsOnly)
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("Übernehmen").performClick()
        rule.eventually { mine(bare.id).ingredients.isNotEmpty() }
        assertEquals(emptyList<String>(), mine(bare.id).steps)
        val firstIngredients = mine(bare.id).ingredients
        // … so the recipe still offers the entry, now for the steps only.
        rule.waitForText("Keine Schritte erkannt.")
        rule.onAllNodesWithText("Kein Rezept erkannt.").assertCountEquals(0)
        rule.onNode(hasText("Rezepttext einfügen") and hasClickAction()).performScrollTo().performClick()
        rule.onNodeWithText("fehlen die Schritte", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Rezept erkennen").assertIsNotEnabled() // starts empty, not with the first text
        rule.onNode(hasSetTextAction()).performTextInput(otherIngredientsAndSteps)
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("2 Schritte werden ergänzt, Zutaten bleiben")
        rule.onNodeWithText("Übernehmen").performClick()
        rule.eventually { mine(bare.id).steps.isNotEmpty() }
        val r = mine(bare.id)
        assertEquals(firstIngredients, r.ingredients) // the second text's potatoes did not replace the spaghetti
        assertEquals(listOf("Kartoffeln kochen.", "Zwiebel braten."), r.steps)
        assertEquals("Rohtext Knoblauch-Nudeln\n\n$ingredientsOnly\n\n$otherIngredientsAndSteps", r.rawText)
        rule.waitForText("Zwiebel braten.")
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(0)
    }

    @Test fun filledRecipeSurvivesRestart() {
        open(bare)
        paste(full)
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("Übernehmen").performClick()
        rule.eventually { mine(bare.id).steps.isNotEmpty() }
        val saved = stored()
        closeAll()
        launch() // new activity, new ViewModel, reads the file again
        rule.waitForText(bare.title)
        assertEquals(saved, stored())
        rule.onNodeWithText(bare.title).performClick()
        rule.waitForText("Alles kochen.")
        rule.onNodeWithText("Spaghetti").assertIsDisplayed()
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(0)
        rule.onNodeWithText("Originaltext").performScrollTo().performClick()
        rule.onNodeWithText("Rohtext Knoblauch-Nudeln\n\n$full").assertExists()
    }

    @Test fun noEntryWhenNothingIsMissing() {
        open(feta)
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(0)
        rule.onAllNodesWithText("Kein Rezept erkannt.").assertCountEquals(0)
        rule.onAllNodesWithText("Keine Schritte erkannt.").assertCountEquals(0)
        rule.onAllNodesWithText("Keine Zutaten erkannt.").assertCountEquals(0)
    }

    @Test fun snackbarSaysWhatWasAdded() {
        open(noSteps)
        paste(otherIngredientsAndSteps)
        rule.waitForText("Das wird ergänzt")
        // Robolectric's clock runs the snackbar's 4 s at once; hold the clock to see it.
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Übernehmen").performClick()
        var seen = false
        repeat(100) {
            if (!seen) {
                rule.mainClock.advanceTimeBy(50)
                seen = rule.onAllNodesWithText("2 Schritte ergänzt").fetchSemanticsNodes().isNotEmpty()
            }
        }
        rule.mainClock.autoAdvance = true
        assertEquals("snackbar \"2 Schritte ergänzt\" shown", true, seen)
    }

    /**
     * BUG (TEST Sprint 6): the snackbar is gone within a few frames instead of ~4 s. MainActivity's
     * `LaunchedEffect(vm.snackbar)` sets `vm.snackbar = null` before `showSnackbar`; the key change restarts the effect on
     * the next recomposition, which cancels `showSnackbar` and dismisses the message. Without that line it stays (checked).
     * Affects "Rezept gespeichert" too. Remove @Ignore once fixed.
     */
    @Ignore("Bug: snackbar cancelled by its own LaunchedEffect key reset (MainActivity.kt), see KDoc")
    @Test fun snackbarStaysReadable() {
        open(noSteps)
        paste(otherIngredientsAndSteps)
        rule.waitForText("Das wird ergänzt")
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Übernehmen").performClick()
        var n = 0
        while (rule.onAllNodesWithText("2 Schritte ergänzt").fetchSemanticsNodes().isEmpty() && n++ < 200) rule.mainClock.advanceTimeBy(16)
        rule.mainClock.advanceTimeBy(1000) // a second later it must still be there (SnackbarDuration.Short = 4 s)
        val still = rule.onAllNodesWithText("2 Schritte ergänzt").fetchSemanticsNodes().isNotEmpty()
        rule.mainClock.autoAdvance = true
        assertEquals("snackbar still shown after 1 s", true, still)
    }
}
