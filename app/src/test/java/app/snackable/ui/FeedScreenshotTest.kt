package app.snackable.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ActivityScenario
import app.snackable.FeedState
import app.snackable.data.FeedItem
import app.snackable.data.Recipe
import app.snackable.ui.theme.SnackableTheme
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Snack-Feed screenshots (DESIGN.md 4.7): portrait and landscape, light and dark. The player area is a placeholder
 * (a fake surface); the stage colour, bar, rail and all states are the real ones. `./gradlew recordRoborazziDebug` writes
 * docs/screenshots/feed_<state>[_land]_<light|dark>.png. The library with its pill is in ScreenshotTest.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FeedScreenshotTest {
    @get:Rule val rule = createEmptyComposeRule()

    private val a = yt("a", "Pfannenglück")
    // The worst case of Retro S6-3: a long creator name.
    private val b = tt("b", "Lea kocht – schnelle Feierabendküche für jeden Tag", "leakocht")
    private val items = listOf(a, b)

    private fun shoot(
        name: String, land: Boolean, state: FeedState = FeedState.Ready(items), online: Boolean = true, start: Int = 0,
        saved: List<FeedItem> = emptyList(), muted: Boolean = false, fail: String? = null,
    ) {
        for (mode in listOf("light", "dark")) {
            RuntimeEnvironment.setQualifiers((if (land) "+land" else "+port") + (if (mode == "dark") "-night" else "-notnight"))
            val session = FeedSession().apply { pageIndex = start; pageId = items.getOrNull(start)?.videoId; this.muted = muted; saved.forEach { justSaved += it.videoId } }
            val surface = FakeSurface()
            val recipes: List<Recipe> = saved.map(::savedAs)
            val scenario = ActivityScenario.launch(ComponentActivity::class.java)
            scenario.onActivity { act ->
                act.setContent { SnackableTheme { FeedContent(FakeFeed(state), surface, session, recipes, online, false, true) { } } }
            }
            rule.waitForIdle()
            rule.runOnUiThread { surface.live.keys.toList().forEach { surface.ready(it) } }; rule.waitForIdle()
            fail?.let { rule.runOnUiThread { surface.fail(it) }; rule.waitForIdle() }
            rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/feed_${name}${if (land) "_land" else ""}_$mode.png")
            scenario.close()
        }
    }

    @Test fun playing() = shoot("play", false)
    @Test fun playingLandscape() = shoot("play", true)
    @Test fun saved() = shoot("saved", false, start = 1, saved = listOf(b), muted = true)
    @Test fun savedLandscape() = shoot("saved", true, start = 1, saved = listOf(b), muted = true)
    @Test fun error() = shoot("error", false, fail = "a")
    @Test fun errorLandscape() = shoot("error", true, fail = "a")
    @Test fun offline() = shoot("offline", false, start = 1, online = false)
    @Test fun offlineLandscape() = shoot("offline", true, start = 1, online = false)
    @Test fun end() = shoot("end", false, start = 2)
    @Test fun endLandscape() = shoot("end", true, start = 2)
    @Test fun loading() = shoot("loading", false, state = FeedState.Loading)
    @Test fun loadingLandscape() = shoot("loading", true, state = FeedState.Loading)
    @Test fun offlineFeed() = shoot("offline_feed", false, state = FeedState.Offline)
    @Test fun unavailable() = shoot("unavailable", false, state = FeedState.Unavailable)
    @Test fun unavailableLandscape() = shoot("unavailable", true, state = FeedState.Unavailable)
}
