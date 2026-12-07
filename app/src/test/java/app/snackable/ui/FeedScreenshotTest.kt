package app.snackable.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asImageBitmap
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
    private val reel = ig("DgpzxtRRZ1K", "Chefkoch", "@chefkoch")
    private val withPoster = yt("p", "Pfannenglück").copy(posterUrl = "https://poster/p.jpg")
    private val items = listOf(a, b, reel)

    /** A recognisable 9:16 poster without network. */
    private val poster = PosterSource { _, _ ->
        val bmp = android.graphics.Bitmap.createBitmap(180, 320, android.graphics.Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bmp).apply {
            drawColor(0xFFD9A441.toInt())
            drawRect(0f, 160f, 180f, 320f, android.graphics.Paint().apply { color = 0xFF8A4B2A.toInt() })
        }
        bmp.asImageBitmap()
    }

    private fun shoot(
        name: String, land: Boolean, state: FeedState = FeedState.Ready(items), online: Boolean = true, start: Int = 0,
        saved: List<FeedItem> = emptyList(), muted: Boolean = false, fail: String? = null,
        list: List<FeedItem> = items, ready: Boolean = true, advanceMs: Long = 0, fontScale: Float = 1f,
    ) {
        for (mode in listOf("light", "dark")) {
            RuntimeEnvironment.setQualifiers((if (land) "+land" else "+port") + (if (mode == "dark") "-night" else "-notnight"))
            val session = FeedSession().apply { pageIndex = start; pageId = list.getOrNull(start)?.videoId; this.muted = muted; saved.forEach { justSaved += it.videoId } }
            val surface = FakeSurface()
            val recipes: List<Recipe> = saved.map(::savedAs)
            val scenario = ActivityScenario.launch(ComponentActivity::class.java)
            scenario.onActivity { act ->
                act.setContent {
                    SnackableTheme {
                        val d = androidx.compose.ui.platform.LocalDensity.current
                        CompositionLocalProvider(
                            LocalPosterSource provides poster,
                            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, fontScale),
                        ) { FeedContent(FakeFeed(if (state is FeedState.Ready) FeedState.Ready(list) else state), surface, session, recipes, online, false, true) { } }
                    }
                }
            }
            rule.waitForIdle()
            if (ready) { rule.runOnUiThread { surface.live.keys.toList().forEach { surface.ready(it) } }; rule.waitForIdle() }
            if (advanceMs > 0) { rule.mainClock.advanceTimeBy(advanceMs); rule.waitForIdle() }
            fail?.let { rule.runOnUiThread { surface.fail(it) }; rule.waitForIdle() }
            rule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/feed_${name}${if (land) "_land" else ""}_$mode.png")
            scenario.close()
        }
    }

    @Test fun instagram() = shoot("instagram", false, start = 2)
    @Test fun instagramLandscape() = shoot("instagram", true, start = 2)
    @Test fun instagramBigFont() = shoot("instagram_bigfont", false, start = 2, fontScale = 2f)
    @Test fun instagramError() = shoot("instagram_error", false, start = 2, fail = "DgpzxtRRZ1K")
    @Test fun poster() = shoot("poster", false, list = listOf(withPoster, b), ready = false)
    @Test fun posterSlow() = shoot("poster_slow", false, list = listOf(withPoster, b), ready = false, advanceMs = 1200)
    @Test fun posterLandscape() = shoot("poster", true, list = listOf(withPoster, b), ready = false, advanceMs = 1200)
    @Test fun noPosterSlow() = shoot("stage_loading", false, ready = false, advanceMs = 1200)
    @Test fun errorBigFont() = shoot("error_bigfont", false, fail = "a", fontScale = 2f)
    @Test fun errorLandscapeBigFont() = shoot("error_bigfont", true, fail = "a", fontScale = 2f)
    @Test fun playing() = shoot("play", false)
    @Test fun playingLandscape() = shoot("play", true)
    @Test fun saved() = shoot("saved", false, start = 1, saved = listOf(b), muted = true)
    @Test fun savedLandscape() = shoot("saved", true, start = 1, saved = listOf(b), muted = true)
    @Test fun error() = shoot("error", false, fail = "a")
    @Test fun errorLandscape() = shoot("error", true, fail = "a")
    @Test fun offline() = shoot("offline", false, start = 1, online = false)
    @Test fun offlineLandscape() = shoot("offline", true, start = 1, online = false)
    @Test fun end() = shoot("end", false, start = 3)
    @Test fun endLandscape() = shoot("end", true, start = 3)
    @Test fun loading() = shoot("loading", false, state = FeedState.Loading)
    @Test fun loadingLandscape() = shoot("loading", true, state = FeedState.Loading)
    @Test fun offlineFeed() = shoot("offline_feed", false, state = FeedState.Offline)
    @Test fun unavailable() = shoot("unavailable", false, state = FeedState.Unavailable)
    @Test fun unavailableLandscape() = shoot("unavailable", true, state = FeedState.Unavailable)
}
