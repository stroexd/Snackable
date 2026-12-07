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
import androidx.compose.ui.test.performClick
import app.snackable.Loaded
import app.snackable.SnackableApp
import app.snackable.data.Platform
import app.snackable.data.Recipe
import kotlinx.coroutines.CompletableDeferred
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
}
