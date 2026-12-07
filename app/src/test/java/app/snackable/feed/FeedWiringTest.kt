package app.snackable.feed

import app.snackable.Loaded
import app.snackable.QuickSaveResult
import app.snackable.SnackableApp
import app.snackable.data.Platform
import app.snackable.data.tiktokFeedItem
import app.snackable.data.youtubeFeedItem
import app.snackable.data.Creator
import app.snackable.ui.clearStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Sprint 8 C1: the feed as the app wires it; "Rezept speichern" goes through the real RecipeStore.quickSave (the load is replaced). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class FeedWiringTest {
    private val app get() = RuntimeEnvironment.getApplication() as SnackableApp

    @Before fun setUp() {
        clearStore()
        app.store.loader = { Loaded(null, null) }
    }

    @Test fun `saving from the feed saves the video, a second tap says already saved`() {
        val yt = youtubeFeedItem(Creator(Platform.YOUTUBE, "Chefkoch", "UC0OcMVmcGhW0pf5diXEgheA", "UUSH0OcMVmcGhW0pf5diXEgheA"), "abc123XYZ_-")
        val tt = tiktokFeedItem(Creator(Platform.TIKTOK, "Chefkoch", "chefkoch"), "7716492519785172246")
        assertEquals(QuickSaveResult.SAVED, app.feed.saveFromFeed(yt))
        assertEquals(QuickSaveResult.ALREADY_SAVED, app.feed.saveFromFeed(yt))
        assertEquals(QuickSaveResult.SAVED, app.feed.saveFromFeed(tt))
        val keys = app.store.ensureLoaded().map { it.videoKey }
        assertTrue("youtube:abc123XYZ_-" in keys)
        assertTrue("tiktok:7716492519785172246" in keys)
    }
}
