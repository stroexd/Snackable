package app.snackable.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import app.snackable.MainActivity
import app.snackable.SnackableViewModel
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text measurement
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FlowsTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() = clearStore()
    @After fun tearDown() {
        closeAll()
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
    }

    private fun openFeta() {
        seed(feta, dal, nudeln)
        launch()
        rule.waitForText("Cremige Feta-Pasta")
        rule.onNodeWithText("Cremige Feta-Pasta").performClick()
        rule.waitForText("Zutaten")
    }

    @Test fun emptyLibraryLeadsToAdd() {
        launch()
        rule.waitForText("Noch keine Rezepte")
        rule.onNodeWithText("Noch keine Rezepte").assertIsDisplayed()
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNodeWithText("Link zum Video").assertIsDisplayed()
        rule.onNodeWithText("Rezept laden").assertIsNotEnabled()
    }

    @Test fun invalidLinkShowsError() {
        launch()
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("https://www.instagram.com/koch_profil/")
        rule.onNodeWithText("Das ist kein Link von TikTok, Instagram oder YouTube.").assertIsDisplayed()
        rule.onNodeWithText("Rezept laden").assertIsNotEnabled()
    }

    @Test fun addStartsWithEmptyLinkField() {
        seed(feta)
        val s = launch()
        rule.waitForText("Cremige Feta-Pasta")
        s.onActivity { ViewModelProvider(it)[SnackableViewModel::class.java].addUrl = "https://www.instagram.com/p/alt/" }
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNodeWithText("Link zum Video").assertIsDisplayed()
        rule.onNodeWithText("https://www.instagram.com/p/alt/").assertDoesNotExist()
    }

    @Test fun offlineThenManualTextMakesRecipe() {
        offline()
        launch()
        rule.onNodeWithContentDescription("Rezept hinzufügen").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("https://vm.tiktok.com/ZMabc/")
        rule.onNodeWithText("Rezept laden").performClick()
        rule.waitForText("Keine Internetverbindung.")
        rule.onNodeWithText("Beschreibung manuell einfügen").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("Pfannkuchen\nZutaten:\n200 g Mehl\n2 Eier\nZubereitung:\n1. Alles verrühren.")
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("2 Zutaten · 1 Schritte")
        rule.onNodeWithText("Speichern").performClick()
        rule.waitForText("Alles verrühren.")
        rule.eventually { stored().size == 1 }
        assertEquals("Pfannkuchen", stored().single().title)
        assertEquals("https://vm.tiktok.com/ZMabc/", stored().single().sourceUrl)
    }

    @Test fun pastedTextFillsEmptyRecipe() {
        offline()
        seed(nudeln.copy(ingredients = emptyList(), steps = emptyList(), servings = null))
        launch()
        rule.waitForText("Knoblauch-Nudeln")
        rule.onNodeWithText("Knoblauch-Nudeln").performClick()
        rule.waitForText("Kein Rezept erkannt.")
        rule.onNodeWithText("Rezepttext einfügen").performClick()
        rule.onNodeWithText("Rezept erkennen").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextInput("Zutaten:\n250 g Spaghetti\n2 Zehen Knoblauch\nZubereitung:\n1. Alles kochen.")
        rule.onNodeWithText("Rezept erkennen").performClick()
        rule.waitForText("Das wird ergänzt")
        rule.onNodeWithText("Übernehmen").performClick()
        rule.waitForText("Alles kochen.") // back on the recipe (the snackbar text is checked in FillSummaryTest)
        rule.eventually { stored().single().steps == listOf("Alles kochen.") }
        val r = stored().single()
        assertEquals(listOf("Spaghetti", "Knoblauch"), r.ingredients.map { it.name })
        assertEquals("Knoblauch-Nudeln", r.title)
        assertEquals("Rohtext Knoblauch-Nudeln\n\nZutaten:\n250 g Spaghetti\n2 Zehen Knoblauch\nZubereitung:\n1. Alles kochen.", r.rawText)
    }

    @Test fun searchFilters() {
        seed(feta, dal, nudeln)
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        launch()
        rule.waitForText("Linsen-Dal")
        rule.onNode(hasSetTextAction()).assertIsNotFocused() // no keyboard popping up on start
        // Keyboard/D-pad start (non-touch mode): the window's first focus must not land in the search field.
        launched.last().onActivity { it.window.decorView.requestFocus(View.FOCUS_FORWARD) }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).assertIsNotFocused()
        rule.onNodeWithContentDescription("Einstellungen").assertDoesNotExist() // no settings: nothing to configure
        rule.onNode(hasSetTextAction()).performTextInput("NUDEL")
        rule.onNodeWithText("Knoblauch-Nudeln").assertIsDisplayed()
        rule.onAllNodesWithText("Linsen-Dal").assertCountEquals(0)
        rule.onNode(hasSetTextAction()).performTextReplacement("feta") // ingredient match
        rule.onNodeWithText("Cremige Feta-Pasta").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextReplacement("xyz")
        rule.onNodeWithText("Kein Rezept zu „xyz“").assertIsDisplayed()
    }

    @Test fun servingsScaleAmountsAndIngredientsToggle() {
        openFeta()
        rule.onNodeWithText("200 g").assertIsDisplayed()
        rule.onNodeWithContentDescription("Eine Portion mehr").performClick()
        rule.onNodeWithContentDescription("Eine Portion mehr").performClick()
        rule.onNodeWithText("4 Portionen").assertIsDisplayed()
        rule.waitForText("400 g")
        rule.onNodeWithText("3 EL").assertIsDisplayed() // 1,5 EL × 2
        rule.onNodeWithText("Original: 2").assertIsDisplayed()

        val pasta = rule.onNode(isToggleable() and hasText("Pasta"))
        pasta.assertIsOff()
        pasta.performClick()
        pasta.assertIsOn()
        pasta.performClick()
        pasta.assertIsOff()
    }

    @Test fun deleteNeedsConfirmation() {
        openFeta()
        val photo = thumbFile(RuntimeEnvironment.getApplication().filesDir, feta.id).apply { parentFile!!.mkdirs(); writeText("jpg") }
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.onNodeWithText("Rezept löschen?").assertIsDisplayed()
        rule.onNodeWithText("Abbrechen").performClick()
        assertEquals(3, stored().size)
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.onNode(hasText("Löschen") and hasClickAction()).performClick()
        rule.waitForText("Linsen-Dal")
        rule.eventually { stored().size == 2 }
        rule.onAllNodesWithText("Cremige Feta-Pasta").assertCountEquals(0)
        rule.eventually { !photo.exists() } // the stored thumbnail goes with the recipe
    }

    @Test fun cookModeSteps() {
        openFeta()
        rule.onNodeWithContentDescription("Kochen").performClick()
        rule.onNodeWithContentDescription("Schritt 1 von 3").assertIsDisplayed()
        rule.onNodeWithText("Zurück").assertDoesNotExist() // hidden on step 1, not a low-contrast disabled button
        rule.onNodeWithText("Weiter").performClick()
        rule.onNodeWithContentDescription("Schritt 2 von 3").assertIsDisplayed()
        rule.onNodeWithText("Zurück").performClick()
        rule.onNodeWithContentDescription("Schritt 1 von 3").assertIsDisplayed()
        rule.onNodeWithText("Weiter").performClick()
        rule.onNodeWithText("Weiter").performClick()
        rule.onNodeWithContentDescription("Schritt 3 von 3").assertIsDisplayed()
        rule.onNodeWithText("Fertig").performClick()
        // Last page: the moment to photograph the food. Camera leads, skipping stays one tap.
        rule.onNodeWithText("Guten Appetit!").assertIsDisplayed()
        rule.onNodeWithText("Foto machen").assertIsDisplayed()
        rule.onNodeWithText("Aus der Galerie wählen").assertIsDisplayed()
        rule.onNodeWithText("Fertig").performClick()
        rule.onNodeWithText("Zutaten").assertIsDisplayed()
    }

    @Test fun longStepIsSplitNeverScrolled() {
        // ~800 characters of prose: more than fits at 24 sp, so it is spread over pages ("Teil 1 von n").
        val long = "Den Backofen auf 200 °C Ober-/Unterhitze vorheizen und ein Blech mit Backpapier auslegen. " +
            "Die Kartoffeln schälen, in ca. 2 cm große Würfel schneiden und in einer großen Schüssel mit 2 EL Olivenöl, " +
            "Salz, Pfeffer und dem gehackten Rosmarin gründlich mischen. Auf dem Blech verteilen und ca. 25 Min. backen, " +
            "dabei nach der Hälfte der Zeit einmal wenden, damit sie von allen Seiten knusprig werden. In der Zwischenzeit " +
            "den Feta zerbröseln, die Frühlingszwiebeln in feine Ringe schneiden und z. B. mit etwas Zitronensaft, Honig " +
            "und einer Prise Chili vermengen. Die Tomaten halbieren, mit Knoblauch und Basilikum mischen und kurz ziehen " +
            "lassen. Sobald die Kartoffeln goldbraun sind, alles auf einer großen Platte anrichten, den Feta darüber " +
            "streuen und mit dem restlichen Olivenöl beträufeln.\nSofort servieren, solange die Kartoffeln noch heiß sind."
        seed(feta.copy(steps = listOf(long, "Guten Appetit.")))
        launch()
        rule.onNodeWithText(feta.title).performClick()
        rule.onNodeWithContentDescription("Kochen").performClick()
        val progress = rule.onNode(hasContentDescription("Schritt 1 von 2, Teil 1 von ", substring = true))
        assertEquals(LiveRegionMode.Polite, progress.fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
        val parts = progress.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single().substringAfterLast(" ").toInt()
        val stepText = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
        val seen = mutableListOf<String>()
        for (part in 1..parts) {
            rule.onNodeWithContentDescription("Schritt 1 von 2, Teil $part von $parts").assertIsDisplayed()
            rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).assertCountEquals(0)
            seen += rule.onNode(stepText).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("") { it.text }
            rule.onNodeWithText("Weiter").performClick()
        }
        // Nothing added or dropped: the parts give the step back, up to whitespace.
        assertEquals(long.filterNot { it.isWhitespace() }, seen.joinToString("").filterNot { it.isWhitespace() })
        rule.onNodeWithContentDescription("Schritt 2 von 2").assertIsDisplayed()
        rule.onNodeWithText("Fertig").assertIsDisplayed()
        rule.onNodeWithText("Zurück").performClick()
        rule.onNodeWithContentDescription("Schritt 1 von 2, Teil $parts von $parts").assertIsDisplayed()
    }

    @Test fun editTitlePersists() {
        openFeta()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Bearbeiten").performClick()
        rule.onNode(hasSetTextAction() and hasText("Cremige Feta-Pasta")).performTextReplacement("Ofen-Feta")
        rule.onNodeWithText("Speichern").performClick()
        rule.waitForText("Ofen-Feta")
        rule.eventually { stored().any { it.title == "Ofen-Feta" } }
        assertEquals(feta.copy(title = "Ofen-Feta"), stored().single { it.id == feta.id })
    }

    @Test fun sourceLinesShowOnRequest() {
        openFeta()
        rule.onAllNodesWithText("„- 100g Feta 🧀“").assertCountEquals(0)
        rule.onNodeWithText("Originalzeilen zeigen").performScrollTo().performClick()
        rule.onNodeWithText("„- 100g Feta 🧀“").assertIsDisplayed()
        rule.onNodeWithText("Originalzeilen ausblenden").performClick()
        rule.onAllNodesWithText("„- 100g Feta 🧀“").assertCountEquals(0)
    }

    @Test fun editOffersPhotoPicker() {
        openFeta()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Bearbeiten").performClick()
        val s = launched.last()
        rule.onNode(hasText("Foto ändern") and hasClickAction()).assertIsDisplayed().performClick()
        s.onActivity { assertEquals(MediaStore.ACTION_PICK_IMAGES, shadowOf(it).nextStartedActivityForResult.intent.action) }
    }

    @Test fun oldRecipeThumbnailMigratesToLocalFile() {
        val png = File(RuntimeEnvironment.getApplication().cacheDir, "remote.png")
        png.outputStream().use { Bitmap.createBitmap(960, 1200, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        seed(feta.copy(thumbnailUrl = png.toURI().toString())) // stands in for an old CDN URL
        launch()
        val photo = thumbFile(RuntimeEnvironment.getApplication().filesDir, feta.id)
        rule.eventually { photo.exists() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(photo.path, it) }
        assertEquals(720 to 720, bounds.outWidth to bounds.outHeight) // only the centered square is shown, so only it is kept
    }

    @Test fun legacyJpegConvertsToSquareWebp() {
        val files = RuntimeEnvironment.getApplication().filesDir
        val photo = thumbFile(files, feta.id)
        val legacy = File(photo.path.removeSuffix(".webp") + ".jpg").apply { parentFile!!.mkdirs() }
        legacy.outputStream().use { Bitmap.createBitmap(720, 1280, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
        seed(feta)
        launch()
        rule.eventually { photo.exists() && !legacy.exists() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(photo.path, it) }
        assertEquals(720 to 720, bounds.outWidth to bounds.outHeight)
    }

    @Test fun startClearsPhotoScratch() {
        val cache = RuntimeEnvironment.getApplication().cacheDir
        val scratch = listOf(File(cache, "preview-1.webp"), File(cache, "pending.webp"), File(cache, "camera/shot.jpg"))
        scratch.forEach { it.parentFile!!.mkdirs(); it.writeText("x") }
        seed(feta)
        launch()
        rule.waitForText("Cremige Feta-Pasta")
        rule.eventually { scratch.none { it.exists() } }
    }

    @Test fun backReturnsToLibrary() {
        seed(feta)
        val s = launch()
        rule.waitForText("Cremige Feta-Pasta")
        rule.onNodeWithText("Cremige Feta-Pasta").performClick()
        rule.waitForText("Zutaten")
        s.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithText("Rezepte und Zutaten durchsuchen").assertIsDisplayed()
        rule.onNodeWithText("Cremige Feta-Pasta").assertIsDisplayed()
    }

    @Test fun shareIntentOpensAddWithUrl() {
        offline()
        val intent = Intent(Intent.ACTION_SEND).setClass(org.robolectric.RuntimeEnvironment.getApplication(), MainActivity::class.java)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Schau mal 😍 https://vm.tiktok.com/ZMabc/ lecker!")
        val s = launch(intent)
        rule.onNodeWithText("Rezept hinzufügen").assertIsDisplayed()
        rule.waitForText("Keine Internetverbindung.") // started automatically
        s.onActivity { assertEquals("https://vm.tiktok.com/ZMabc/", ViewModelProvider(it)[SnackableViewModel::class.java].addUrl) }
    }

    @Test fun touchTargetsAtLeast48dp() {
        seed(feta, dal, nudeln)
        launch()
        rule.waitForText("Linsen-Dal")
        assertTouchTargets("Library")
        rule.onNodeWithText("Cremige Feta-Pasta").performClick()
        rule.waitForText("Zutaten")
        assertTouchTargets("Recipe")
    }

    private fun assertTouchTargets(screen: String) {
        val density = rule.density
        val small = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter {
            val r = it.touchBoundsInRoot
            with(density) { r.width.toDp().value < 47.5f || r.height.toDp().value < 47.5f }
        }.map { (it.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: it.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()) + " " + it.touchBoundsInRoot }
        assertEquals("$screen: clickable nodes below 48dp", emptyList<String>(), small)
    }
}
