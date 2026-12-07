package app.snackable.ui

import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import app.snackable.FeedLog
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * Sprint 8b TEST: the real [WebPlayerSurface] on Robolectric's WebView shadow: page and base URL, the `Snack` bridge (ready,
 * error), what the controller sends to the page, the 15 s timeout (AC 6.5-8), navigations of the main frame (AC 6.5-7) and the
 * Feed-Log lines (AC 6.5-9). What the embeds do inside the page is measured in Chromium (T2).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WebPlayerSurfaceTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private var readies = 0
    private var errors = 0
    private var player: FeedPlayer? = null
    private val tiktok = FeedItem(Platform.TIKTOK, "7312345678901234567", "https://www.tiktok.com/@ben/video/7312345678901234567", "Ben", "@ben")

    @Before fun clearLog() = FeedLog.clear()

    private fun show(item: FeedItem = tiktok): WebView {
        rule.setContent { WebPlayerSurface.Content(item, Modifier.size(200.dp, 356.dp), { readies++ }, { errors++ }, { player = it }) }
        rule.waitForIdle()
        return find(rule.activity.window.decorView) ?: error("no WebView")
    }

    private fun find(v: View): WebView? = when (v) {
        is WebView -> v
        is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it)) }
        else -> null
    }

    private fun event(web: WebView, kind: String) {
        val bridge = shadowOf(web).getJavascriptInterface("Snack")
        bridge.javaClass.getMethod("event", String::class.java).invoke(bridge, kind)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun request(url: String, main: Boolean = true) = object : WebResourceRequest {
        override fun getUrl(): Uri = Uri.parse(url)
        override fun isForMainFrame() = main
        override fun isRedirect() = false
        override fun hasGesture() = true
        override fun getMethod() = "GET"
        override fun getRequestHeaders() = emptyMap<String, String>()
    }

    @Test fun loadsThePageOfThePlatformWithTheAppIdAsBase() {
        val web = show()
        val load = shadowOf(web).lastLoadDataWithBaseURL
        assertEquals("https://" + RuntimeEnvironment.getApplication().packageName, load.baseUrl)
        assertEquals(playerHtml(tiktok), load.data)
        assertTrue(FeedLog.lines().any { it.endsWith("TikTok 7312345678901234567 laden") })
    }

    @Test fun readyFromTheBridgeReachesThePageAndTheLogAndTheControllerSteersThePage() {
        val web = show()
        event(web, "ready")
        assertEquals(1, readies)
        assertEquals("window.snack&&snack.set(false,false)", shadowOf(web).lastEvaluatedJavascript)
        assertTrue(FeedLog.lines().any { Regex(""".* TikTok 7312345678901234567 ready \d+ ms$""").matches(it) })
        player!!.play(); assertEquals("window.snack&&snack.set(true,false)", shadowOf(web).lastEvaluatedJavascript)
        player!!.setMuted(true); assertEquals("window.snack&&snack.set(true,true)", shadowOf(web).lastEvaluatedJavascript)
        player!!.pause(); assertEquals("window.snack&&snack.set(false,true)", shadowOf(web).lastEvaluatedJavascript)
    }

    @Test fun anErrorCodeShowsTheCardAndIsLogged() {
        val web = show()
        event(web, "error:150")
        assertEquals(1, errors)
        assertTrue(FeedLog.lines().any { it.contains("TikTok 7312345678901234567 Fehler 150 ") })
    }

    @Test fun fifteenSecondsWithoutReadyGiveTheCardOnceAndAReadyPlayerNeverTimesOut() {
        show()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(14_900))
        assertEquals(0, errors)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
        assertEquals(1, errors)
        assertTrue(FeedLog.lines().any { it.contains("Timeout") })
    }

    @Test fun aReadyPlayerNeverTimesOut() {
        val web = show()
        event(web, "ready")
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30))
        assertEquals(0, errors)
    }

    @Test fun mainFrameNavigationsOpenOnlyThePlatformsOutsideAndTheStageNeverShowsThem() {
        val web = show()
        val client = shadowOf(web).webViewClient
        val app = shadowOf(RuntimeEnvironment.getApplication())
        app.clearNextStartedActivities()
        assertTrue(client.shouldOverrideUrlLoading(web, request("https://evil.com/phish")))
        assertNull("nothing opened for a foreign host", app.nextStartedActivity)
        assertTrue(client.shouldOverrideUrlLoading(web, request("https://www.tiktok.com/@ben/video/1")))
        val started = app.nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("https://www.tiktok.com/@ben/video/1", started.dataString)
        assertFalse("the players' own frames navigate freely", client.shouldOverrideUrlLoading(web, request("https://evil.com/", main = false)))
        assertNull(app.nextStartedActivity)
    }
}
