package app.snackable

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import android.content.ClipboardManager
import app.snackable.spike.EmbedSpikeActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Sprint 8b TEST (AC 6.5-9): the feed's sources write into [FeedLog], and the debug build's embed spike shows it in the tab
 * "Feed-Log" and copies it with "Log kopieren" (the steps of DEVICE_CHECK "Gerätetest 2").
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeedLogWiringTest {
    @get:Rule val rule = createAndroidComposeRule<EmbedSpikeActivity>()

    @Test fun theAppsFeedSourcesLogIntoTheFeedLog() {
        FeedLog.clear()
        val repo = (RuntimeEnvironment.getApplication() as SnackableApp).feed // created only, nothing loads before items is read
        val sources = FeedRepository::class.java.getDeclaredField("sources").apply { isAccessible = true }.get(repo) as FeedSources
        @Suppress("UNCHECKED_CAST")
        val log = FeedSources::class.java.getDeclaredField("log").apply { isAccessible = true }.get(sources) as (String) -> Unit
        log("YouTube Chefkoch: 15 IDs in 80 ms")
        assertTrue(FeedLog.lines().last().endsWith("YouTube Chefkoch: 15 IDs in 80 ms"))
    }

    @Test fun theSpikeShowsTheFeedLogAndCopiesIt() {
        FeedLog.clear()
        FeedLog.add("TikTok 123 ready 1700 ms")
        rule.onNodeWithText("Feed-Log").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("1 Zeilen").assertExists()
        rule.onNodeWithText("Log kopieren").performClick()
        rule.waitForIdle()
        val clip = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java).primaryClip!!
        assertEquals(1, clip.itemCount)
        assertTrue(clip.getItemAt(0).text.toString().endsWith("TikTok 123 ready 1700 ms"))
        rule.onNodeWithText("Reel").performClick() // the tabs stay reachable from the Feed-Log
        rule.waitForIdle()
        rule.onNodeWithText("1 Zeilen").assertDoesNotExist()
    }
}
