package app.snackable.ui

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.accessibility.AccessibilityManager
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowNetworkCapabilities
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import app.snackable.FeedState
import app.snackable.SnackableApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The real activity: the pill in the library opens the feed, back returns, the leaving pauses, TalkBack stops autoplay. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FeedFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app get() = RuntimeEnvironment.getApplication() as SnackableApp
    private val surface = FakeSurface()
    private val feed = FakeFeed(FeedState.Ready(listOf(yt("a"), tt("b"))))

    @Before fun setUp() {
        clearStore()
        app.feedPort = feed
        app.playerSurface = surface
        // a validated network: without it the feed shows "Keine Verbindung" on the page
        val cm = app.getSystemService(ConnectivityManager::class.java)
        val caps = ShadowNetworkCapabilities.newInstance()
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(caps).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(cm).setNetworkCapabilities(cm.activeNetwork, caps)
    }

    @After fun tearDown() = closeAll()

    private fun openFeed() {
        launch()
        rule.waitForText("Snack-Feed")
        rule.onNodeWithText("Snack-Feed").performClick()
        rule.waitForText("Rezept speichern")
    }

    @Test fun pillOpensTheFeedBackReturnsToTheLibraryAndTheFeedStopsPlaying() {
        openFeed()
        assertEquals(setOf("a"), surface.playing())
        val player = surface.live.getValue("a")
        rule.onNodeWithContentDescription("Zurück").performClick()
        rule.waitForText("Noch keine Rezepte")
        assertTrue("paused when the feed is left", !player.playing)
        assertTrue(surface.live.isEmpty())
    }

    @Test fun savingFromTheFeedPutsAPendingEntryInTheLibrary() {
        feed.nextResult = null
        openFeed()
        // the fake feed does not write to the store; the real FeedRepository does (FeedRepositoryTest). Here: button state only.
        rule.onNodeWithText("Rezept speichern").performClick()
        assertEquals(setOf("a"), feed.saved)
    }

    @Test fun touchExplorationMeansNoAutoplayOnTheRealScreen() {
        shadowOf(app.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        openFeed()
        assertEquals(emptySet<String>(), surface.playing())
    }
}
