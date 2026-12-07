package app.snackable.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import app.snackable.Loaded
import app.snackable.SnackableApp
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.Ingredient
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Quick-saved entries in the UI (DESIGN.md §4.1, §4.3): tile "lädt", mark "Ohne Rezept", detail "lädt". */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class PendingUiTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() = clearStore()
    @After fun tearDown() = closeAll()

    private val loading = Recipe(
        id = 9, title = "TikTok-Video", servings = null, totalMinutes = null, ingredients = emptyList(), steps = emptyList(), tags = emptyList(),
        sourceUrl = "https://www.tiktok.com/@koch/video/7234567890123456789", platform = Platform.TIKTOK, thumbnailUrl = null,
        rawText = "", createdAt = 9, videoKey = "tiktok:7234567890123456789", pending = true, loadAttempts = 1,
    )
    private val empty = Recipe(
        id = 4, title = "Scharfe Erdnuss-Nudeln", servings = null, totalMinutes = null, ingredients = emptyList(), steps = emptyList(), tags = emptyList(),
        sourceUrl = "https://www.instagram.com/reel/abc/", platform = Platform.INSTAGRAM, thumbnailUrl = null, rawText = "x", createdAt = 4,
    )

    private fun start(vararg r: Recipe) {
        seed(*r)
        (RuntimeEnvironment.getApplication() as SnackableApp).store.loader = { CompletableDeferred<Loaded>().await() } // loads hang
        launch()
        rule.waitForText("TikTok-Video")
    }

    @Test fun tileShowsLoadingAndTheMarkOnlyOnFinishedEmptyEntries() {
        start(loading, empty, feta)
        rule.onNodeWithText("Rezept wird geladen…").assertIsDisplayed()
        rule.onAllNodesWithText("Ohne Rezept").assertCountEquals(1) // not on the loading tile, not on the full recipe
    }

    @Test fun detailLoadingHasNoPrimaryActionNoEditAndALiveRegion() {
        start(loading, feta)
        rule.onNodeWithText("TikTok-Video").performClick()
        rule.waitForText("Das dauert meist nur ein paar Sekunden. Du kannst die App solange verlassen.")
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(0)
        rule.onAllNodesWithText("Selbst eintragen").assertCountEquals(0)
        rule.onAllNodesWithText("Originaltext").assertCountEquals(0)
        rule.onAllNodesWithText("Kochen").assertCountEquals(0)
        rule.onNodeWithText("Originalvideo öffnen").assertIsDisplayed()
        rule.onNode(SemanticsMatcher("live region polite") { it.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite })
            .assertIsDisplayed()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Teilen").assertIsDisplayed()
        rule.onNodeWithText("Löschen").assertIsDisplayed()
        rule.onAllNodesWithText("Bearbeiten").assertCountEquals(0)
    }

    @Test fun finishedEmptyEntryKeepsTheSprint6Way() {
        start(loading, empty)
        rule.onNodeWithText("Scharfe Erdnuss-Nudeln").performClick()
        rule.waitForText("Kein Rezept erkannt.")
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(1)
    }

    // ---------- TEST Sprint 7: process death, end of loading, delete while loading ----------

    private val app get() = RuntimeEnvironment.getApplication() as SnackableApp

    private fun startWith(loader: suspend (String) -> Loaded, vararg r: Recipe) {
        seed(*r)
        app.store.loader = loader
        launch()
    }

    /** Freigabe Nr. 11: a load cut off twice by process death is given up at the next start, never "lädt" forever. */
    @Test fun entryLeftLoadingByTwoKilledProcessesIsOhneRezeptAtStart() {
        startWith({ error("must not load again") }, loading.copy(loadAttempts = 2), feta)
        rule.waitForText("Ohne Rezept")
        rule.onAllNodesWithText("Rezept wird geladen…").assertCountEquals(0)
        rule.onNodeWithText("TikTok-Video").performClick()
        rule.waitForText("Kein Rezept erkannt.")
        rule.onAllNodesWithText("Rezepttext einfügen").assertCountEquals(1) // AC 4
        assertFalse(stored().first { it.id == 9L }.pending)
    }

    /** AC 4 after process death: the app start resumes the load; if that fails too, the entry becomes "Ohne Rezept". */
    @Test fun appStartResumesTheLoadAndAFailureEndsAsOhneRezept() {
        val calls = mutableListOf<String>()
        startWith({ calls += it; error("offline") }, loading, feta)
        rule.waitForText("Ohne Rezept")
        rule.onAllNodesWithText("Rezept wird geladen…").assertCountEquals(0)
        assertEquals(listOf(loading.sourceUrl), calls)
        assertTrue(stored().first { it.id == 9L }.withoutRecipeOnDisk())
    }

    private fun Recipe.withoutRecipeOnDisk() = !pending && ingredients.isEmpty() && steps.isEmpty()

    /** §4.3: the open detail changes in place when the load ends (no navigation), and "Bearbeiten" comes back. */
    @Test fun openDetailTurnsIntoTheRecipeWhenLoadingEnds() {
        val gate = CompletableDeferred<Loaded>()
        startWith({ gate.await() }, loading, feta)
        rule.waitForText("TikTok-Video")
        rule.onNodeWithText("TikTok-Video").performClick()
        rule.waitForText("Rezept wird geladen…")
        gate.complete(
            Loaded(
                loading.videoKey,
                feta.copy(id = 0, title = "Ofen-Gnocchi", ingredients = listOf(Ingredient(400.0, "g", "Gnocchi", "400 g Gnocchi")), sourceUrl = loading.sourceUrl),
            ),
        )
        rule.waitForText("Ofen-Gnocchi")
        rule.waitForText("Gnocchi")
        rule.onAllNodesWithText("Rezept wird geladen…").assertCountEquals(0)
        rule.onNodeWithContentDescription("Kochen").assertIsDisplayed()
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Bearbeiten").assertIsDisplayed()
    }

    /** Freigabe Nr. 6: deleting while loading wins; the late result does not bring the entry back. */
    @Test fun deletingWhileLoadingStaysDeleted() {
        val gate = CompletableDeferred<Loaded>()
        startWith({ gate.await() }, loading, feta)
        rule.waitForText("TikTok-Video")
        rule.onNodeWithText("TikTok-Video").performClick()
        rule.waitForText("Rezept wird geladen…")
        rule.onNodeWithContentDescription("Weitere Optionen").performClick()
        rule.onNodeWithText("Löschen").performClick()
        rule.onNode(hasText("Löschen") and hasClickAction()).performClick()
        rule.waitForText(feta.title)
        gate.complete(Loaded(loading.videoKey, feta.copy(id = 0, title = "Ofen-Gnocchi", sourceUrl = loading.sourceUrl)))
        Thread.sleep(300)
        rule.waitForIdle()
        rule.onAllNodesWithText("TikTok-Video").assertCountEquals(0)
        rule.onAllNodesWithText("Ofen-Gnocchi").assertCountEquals(0)
        assertEquals(listOf(feta.id), stored().map { it.id })
    }

    /** DESIGN §4.1: entries from before Sprint 7 without ingredients and steps get the mark too (file written by Sprint 6). */
    @Test fun oldEntryWithoutAnythingGetsTheMark() {
        store.writeText(
            """[{"id":1,"title":"Alte Notiz","servings":null,"totalMinutes":null,"ingredients":[],"steps":[],"tags":[],""" +
                """"sourceUrl":"https://www.instagram.com/reel/C1abc/","platform":"INSTAGRAM","thumbnailUrl":null,"rawText":"x","favorite":false,"createdAt":1,"websiteUrl":null}]""",
        )
        app.store.reloadFromFile()
        launch()
        rule.waitForText("Alte Notiz")
        rule.onAllNodesWithText("Ohne Rezept").assertCountEquals(1)
    }
}
