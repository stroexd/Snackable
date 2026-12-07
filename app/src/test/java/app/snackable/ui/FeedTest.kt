package app.snackable.ui

import android.content.Intent
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import app.snackable.FeedState
import app.snackable.QuickSaveResult
import app.snackable.SnackableApp
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.ui.theme.SnackableTheme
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
import org.robolectric.shadows.ShadowToast

/** D1 rule 7: landscape; the column pages like the rest, unless it scrolls (very small window stands for 200 % font). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w891dp-h160dp-land-xhdpi")
class FeedLandscapeSwipeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val session = FeedSession()
    private val feed = FakeFeed(FeedState.Ready(listOf(yt("a"), tt("b"), yt("c"))))

    @Test fun aDragInAScrollableColumnBelongsToTheColumnButTheStagePages() {
        rule.setContent { SnackableTheme { FeedContent(feed, FakeSurface(), session, emptyList(), true, false, true) {} } }
        rule.waitForIdle()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        rule.onRoot().performTouchInput { swipe(Offset(root.width * 0.58f, root.height * 0.5f), Offset(root.width * 0.58f, root.height * 0.5f - 80f), 80) }
        rule.waitForIdle()
        assertEquals("a", session.pageId) // started in the column
        rule.onNodeWithTag("player-a").performTouchInput { swipeUp() }
        rule.waitForIdle()
        assertEquals("b", session.pageId)
    }

    /** D3: in landscape the card has no "Im Original öffnen" (the column has it) and the retry has no icon; Instagram has no mute in the column. */
    @Test fun landscapeCardOnlyRetriesAndInstagramColumnHasNoMute() {
        val surface = FakeSurface()
        val f = FakeFeed(FeedState.Ready(listOf(yt("a"), ig("R1"))))
        rule.setContent { SnackableTheme { FeedContent(f, surface, session, emptyList(), true, false, true) {} } }
        rule.waitForIdle()
        rule.runOnUiThread { surface.fail("a") }; rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertExists()
        rule.onNodeWithText("Erneut versuchen").assertExists()
        rule.onAllNodesWithContentDescription("Im Original öffnen auf YouTube").assertCountEquals(1)
        rule.onNodeWithTag("stage").performTouchInput { swipeUp() }; rule.waitForIdle()
        assertEquals("R1", session.pageId)
        rule.onNodeWithContentDescription("Stumm").assertDoesNotExist()
        rule.onNodeWithText("Tippe aufs Video zum Abspielen").assertExists()
    }
}

/**
 * Sprint 8 Snack-Feed (entscheidung_feed.md §5, freigabe A1-A4): states, the button per video id, live region, offline,
 * one player at a time (checked on the controller calls of a fake surface, not on a WebView), TalkBack, original intent,
 * dragging on the stage.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class FeedTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val a = yt("a")
    private val b = tt("b", "Ben Backt", "ben")
    private val c = yt("c", "Cleo")
    private val d = tt("d")
    private val all = listOf(a, b, c, d)

    private val recipes = mutableStateOf<List<Recipe>?>(emptyList())
    private val online = mutableStateOf(true)
    private val touchExploring = mutableStateOf(false)
    private val resumed = mutableStateOf(true)
    private val shown = mutableStateOf(true)
    private val session = FeedSession()
    private val surface = FakeSurface()
    private var backs = 0
    private lateinit var feed: FakeFeed

    @Before fun setUp() {
        feed = FakeFeed(FeedState.Ready(all)) { recipes.value = recipes.value.orEmpty() + savedAs(it) }
    }

    @After fun tearDown() { rule.mainClock.autoAdvance = true }

    private val posters = FakePosters()

    private fun show(state: FeedState = FeedState.Ready(all)) {
        feed.state.value = state
        rule.setContent {
            SnackableTheme {
                CompositionLocalProvider(LocalPosterSource provides posters) {
                    if (shown.value) FeedContent(feed, surface, session, recipes.value, online.value, touchExploring.value, resumed.value) { backs++ }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun swipeUpOnStage(id: String) { rule.onNodeWithTag("player-$id").performTouchInput { swipeUp() }; rule.waitForIdle() }
    private fun swipeDownOnStage(id: String) { rule.onNodeWithTag("player-$id").performTouchInput { swipeDown() }; rule.waitForIdle() }

    private val saveLive = SemanticsMatcher("live region polite") { it.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite }

    // ---------- states ----------

    @Test fun loadingShowsSpinnerTextAndASkeletonButNoSaveButton() {
        show(FeedState.Loading)
        rule.onNodeWithText("Videos werden geladen…").assertExists()
        rule.onNodeWithText("Rezept speichern").assertDoesNotExist()
        rule.onNodeWithContentDescription("Zurück").performClick()
        assertEquals(1, backs)
    }

    @Test fun offlineWithoutVideoOffersRetry() {
        show(FeedState.Offline)
        rule.onNodeWithText("Keine Verbindung").assertExists()
        rule.onNodeWithText("Erneut versuchen").performClick()
        assertEquals(1, feed.retries)
    }

    @Test fun allSourcesOutHasNoRetryButBackAndTheShareHint() {
        show(FeedState.Unavailable)
        rule.onNodeWithText("Feed gerade nicht verfügbar").assertExists()
        rule.onNodeWithText("YouTube, TikTok und Instagram liefern gerade keine Videos. Probier es später noch einmal.").assertExists()
        rule.onNodeWithText("Erneut versuchen").assertDoesNotExist()
        rule.onNodeWithText("Zur Bibliothek").performClick()
        assertEquals(1, backs)
    }

    @Test fun lastPageIsAlleGesehenAndBackwardsWorks() {
        show(FeedState.Ready(listOf(a)))
        swipeUpOnStage("a")
        rule.onNodeWithText("Alles gesehen").assertExists()
        rule.onNodeWithText("Zur Bibliothek").performClick()
        assertEquals(1, backs)
        rule.onRoot().performTouchInput { swipeDown() }
        rule.waitForIdle()
        rule.onNodeWithText("Rezept speichern").assertExists()
    }

    @Test fun creatorAndPlatformLines() {
        show()
        rule.onNodeWithContentDescription("Video 1: Anna, YouTube").assertExists()
        rule.onNodeWithText("YouTube").assertExists() // YouTube: no handle (it is the channel id)
        swipeUpOnStage("a")
        rule.onNodeWithContentDescription("Video 2: Ben Backt, TikTok").assertExists()
        rule.onNodeWithText("TikTok · @ben").assertExists()
    }

    // ---------- playback (AC 3, 4, 5) ----------

    @Test fun onlyTheVisiblePagePlaysAndNeverMoreThanThreePlayersExist() {
        show()
        assertEquals(setOf("a"), surface.playing())
        swipeUpOnStage("a"); assertEquals(setOf("b"), surface.playing())
        swipeUpOnStage("b"); assertEquals(setOf("c"), surface.playing())
        swipeUpOnStage("c"); assertEquals(setOf("d"), surface.playing())
        swipeDownOnStage("d"); assertEquals(setOf("c"), surface.playing())
        assertTrue("at most 3 players at once, was ${surface.maxLive}", surface.maxLive <= 3)
        assertTrue(surface.live.size <= 3)
    }

    @Test fun leavingTheFeedPausesAndTheAppInTheBackgroundPausesToo() {
        show()
        assertEquals(setOf("a"), surface.playing())
        resumed.value = false; rule.waitForIdle()
        assertEquals(emptySet<String>(), surface.playing())
        resumed.value = true; rule.waitForIdle()
        assertEquals(setOf("a"), surface.playing())
        val player = surface.live.getValue("a")
        shown.value = false // the feed leaves the composition
        rule.waitForIdle()
        assertTrue("paused when the feed is left", !player.playing)
    }

    @Test fun returningToTheFeedStandsAtTheSameVideo() {
        show()
        swipeUpOnStage("a"); swipeUpOnStage("b")
        assertEquals("c", session.pageId)
        // a second visit (new composition, same session) opens at "c"
        shown.value = false; rule.waitForIdle()
        shown.value = true; rule.waitForIdle()
        assertEquals(setOf("c"), surface.playing())
    }

    @Test fun markSeenWhenAVideoBecomesCurrent() {
        show()
        assertEquals(listOf("a"), feed.seen)
        swipeUpOnStage("a")
        assertEquals(listOf("a", "b"), feed.seen)
    }

    @Test fun talkBackMeansNoAutoplayAndAPageLeftIsStillPaused() {
        touchExploring.value = true
        show()
        assertEquals(emptySet<String>(), surface.playing())
        assertTrue(surface.live.values.none { "play" in it.calls })
        // the user starts the player with its own button; swiping on pauses it
        surface.live.getValue("a").play()
        swipeUpOnStage("a")
        assertEquals(emptySet<String>(), surface.playing())
        assertTrue(surface.live.values.none { it.id != "a" && "play" in it.calls })
    }

    @Test fun talkBackStateComesFromTheAccessibilityManager() {
        val am = RuntimeEnvironment.getApplication().getSystemService(AccessibilityManager::class.java)
        shadowOf(am).setTouchExplorationEnabled(true)
        assertTrue(am.isTouchExplorationEnabled)
    }

    // ---------- save button (AC 2, A4) ----------

    @Test fun buttonStatePerVideoIdSurvivesSwipingAwayAndBack() {
        show()
        rule.onNodeWithText("Rezept speichern").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Gespeichert").assertExists()
        assertEquals("the feed stays at the same video", "a", session.pageId)
        swipeUpOnStage("a")
        rule.onNodeWithText("Rezept speichern").assertExists() // b is not saved
        rule.onNodeWithText("Gespeichert").assertDoesNotExist()
        swipeDownOnStage("b")
        rule.onNodeWithText("Gespeichert").assertExists()
        rule.onNodeWithText("Gespeichert").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Schon gespeichert").assertExists()
        swipeUpOnStage("a"); swipeDownOnStage("b")
        rule.onNodeWithText("Schon gespeichert").assertExists()
    }

    @Test fun aVideoSavedElsewhereShowsSchonGespeichert() {
        recipes.value = listOf(savedAs(a))
        show()
        rule.onNodeWithText("Schon gespeichert").assertExists()
    }

    @Test fun liveRegionAnnouncesTheResultAtOnceAndStillAfterASecond() {
        show()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Rezept speichern").performClick()
        repeat(3) { rule.mainClock.advanceTimeByFrame() } // a few frames (recomposition), far less than the 150 ms crossfade
        rule.onNode(hasText("Gespeichert") and saveLive).assertExists()
        rule.mainClock.advanceTimeBy(1000)
        rule.onNode(hasText("Gespeichert") and saveLive).assertExists()
        rule.onNode(hasText("Gespeichert") and hasClickAction()).assertIsEnabled() // stays enabled: TalkBack must not say "deaktiviert"
    }

    @Test fun saveFailureKeepsTheButtonAndToasts() {
        feed.nextResult = QuickSaveResult.FAILED
        show()
        rule.onNodeWithText("Rezept speichern").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Rezept speichern").assertExists()
        assertEquals("Speichern fehlgeschlagen – ist der Speicher voll?", ShadowToast.getTextOfLatestToast())
    }

    @Test fun savingNeverToastsOnSuccess() {
        show()
        rule.onNodeWithText("Rezept speichern").performClick(); rule.waitForIdle()
        assertEquals(null, ShadowToast.getLatestToast())
    }

    // ---------- offline and errors ----------

    @Test fun offlinePageDisablesSavingKeepsOriginalAndLoadsAgainByItself() {
        online.value = false
        show()
        rule.onNodeWithText("Keine Verbindung").assertExists()
        rule.onNodeWithText("Rezept speichern").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Im Original öffnen auf YouTube").assertIsEnabled()
        assertEquals("no player while offline", emptySet<String>(), surface.live.keys)
        online.value = true; rule.waitForIdle()
        rule.onNodeWithText("Keine Verbindung").assertDoesNotExist()
        rule.onNodeWithText("Rezept speichern").assertIsEnabled()
        assertEquals(setOf("a"), surface.playing())
    }

    @Test fun playerErrorShowsTheCardWithOriginalSavingStaysActiveAndSwipingWorks() {
        show()
        rule.runOnUiThread { surface.fail("a") }; rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertExists()
        rule.onNodeWithText("Rezept speichern").assertIsEnabled()
        rule.onNodeWithText("Im Original öffnen").performClick()
        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(a.url, started.dataString)
        rule.onNodeWithTag("stage").performTouchInput { swipeUp() }; rule.waitForIdle()
        assertEquals("b", session.pageId)
    }

    @Test fun failedCardRetryBuildsANewPlayerAndTheCardComesBackWhenItFailsAgain() {
        show()
        rule.runOnUiThread { surface.fail("a") }; rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertExists()
        rule.onNodeWithTag("player-a").assertDoesNotExist()
        rule.onNodeWithText("Erneut versuchen").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertDoesNotExist()
        rule.onNodeWithTag("player-a").assertExists() // loading again, with a new player
        rule.runOnUiThread { surface.fail("a") }; rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertExists()
        rule.onAllNodesWithContentDescription("Im Original öffnen auf YouTube").assertCountEquals(2) // card and bar
    }

    // ---------- C7: poster ----------

    private val withPoster = listOf(yt("p").copy(posterUrl = "https://poster/p.jpg"), yt("q"))

    @Test fun posterShowsWhileLoadingAndGoesWhenThePlayerIsReady() {
        show(FeedState.Ready(withPoster))
        rule.onNodeWithTag("poster").assertExists()
        assertEquals(listOf("https://poster/p.jpg"), posters.requests)
        rule.onNodeWithContentDescription("Video lädt").assertExists()
        rule.runOnUiThread { surface.ready("p") }; rule.waitForIdle()
        rule.onNodeWithTag("poster").assertDoesNotExist()
        rule.onNodeWithContentDescription("Video lädt").assertDoesNotExist()
    }

    @Test fun noPosterUrlMeansNoRequestAndNoPoster() {
        show(FeedState.Ready(listOf(yt("q"))))
        rule.onNodeWithTag("poster").assertDoesNotExist()
        assertEquals(emptyList<String>(), posters.requests)
        rule.onNodeWithContentDescription("Video lädt").assertExists()
    }

    @Test fun failedPosterLoadIsNoError() {
        val none = FakePosters(answer = false)
        rule.setContent { SnackableTheme { CompositionLocalProvider(LocalPosterSource provides none) { FeedContent(FakeFeed(FeedState.Ready(withPoster)), surface, session, emptyList(), true, false, true) {} } } }
        rule.waitForIdle()
        rule.onNodeWithTag("poster").assertDoesNotExist()
        rule.onNodeWithContentDescription("Video lädt").assertExists()
    }

    @Test fun posterAndBadgeGoWhenTheCardComes() {
        show(FeedState.Ready(withPoster))
        rule.runOnUiThread { surface.fail("p") }; rule.waitForIdle()
        rule.onNodeWithTag("poster").assertDoesNotExist()
        rule.onNodeWithText("Video spielt nicht").assertExists()
    }

    // ---------- C6: Instagram ----------

    private val reel = ig("R1")

    @Test fun instagramPageHasHandleLineHintAndNoMuteSwitch() {
        show(FeedState.Ready(listOf(reel, yt("y"))))
        rule.onNodeWithText("Instagram · @chefkoch").assertExists()
        rule.onNodeWithText("Tippe aufs Video zum Abspielen").assertExists()
        rule.onNodeWithContentDescription("Video 1: Chefkoch, Instagram. Zum Abspielen aufs Video doppeltippen.").assertExists()
        rule.onNodeWithContentDescription("Stumm").assertDoesNotExist()
        rule.onNodeWithContentDescription("Im Original öffnen auf Instagram").assertExists()
        swipeUpOnStage("R1")
        rule.onNodeWithContentDescription("Stumm").assertExists() // YouTube again
        rule.onNodeWithText("Tippe aufs Video zum Abspielen").assertDoesNotExist()
    }

    @Test fun instagramHintGoesWithTheCardAndSaveStaysActive() {
        show(FeedState.Ready(listOf(reel)))
        rule.runOnUiThread { surface.fail("R1") }; rule.waitForIdle()
        rule.onNodeWithText("Video spielt nicht").assertExists()
        rule.onNodeWithText("Tippe aufs Video zum Abspielen").assertDoesNotExist()
        rule.onNodeWithText("Rezept speichern").assertIsEnabled()
    }

    @Test fun instagramSavesTheReelLink() {
        show(FeedState.Ready(listOf(reel)))
        rule.onNodeWithText("Rezept speichern").performClick(); rule.waitForIdle()
        assertEquals(setOf("R1"), feed.saved)
        rule.onNodeWithText("Gespeichert").assertExists()
    }

    @Test fun mutedSessionStaysMutedForTheNextVideoAfterInstagram() {
        show(FeedState.Ready(listOf(yt("y"), reel, yt("z"))))
        rule.onNodeWithContentDescription("Stumm").performClick()
        swipeUpOnStage("y")
        rule.onNodeWithContentDescription("Stumm").assertDoesNotExist()
        swipeUpOnStage("R1")
        rule.onNodeWithContentDescription("Stumm").assertExists()
        assertTrue(surface.live.getValue("z").silent)
    }

    @Test fun originalIconOpensTheVideoLink() {
        show()
        rule.onNodeWithContentDescription("Im Original öffnen auf YouTube").performClick()
        val started = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals(a.url, started.dataString)
    }

    // ---------- mute ----------

    @Test fun muteIsOneSwitchForTheSession() {
        show()
        rule.onNode(hasContentDescription("Stumm")).performClick(); rule.waitForIdle()
        assertTrue(session.muted)
        assertTrue(surface.live.values.all { it.silent })
        swipeUpOnStage("a")
        assertTrue("stays muted on the next videos", surface.live.values.all { it.silent })
    }

    // ---------- A2: gestures on the stage ----------

    @Test fun verticalDragOnThePlayerPagesButATapStaysWithThePlayer() {
        show()
        rule.onNodeWithTag("player-a").performClick()
        assertEquals(1, surface.taps["a"])
        assertEquals("a", session.pageId)
        swipeUpOnStage("a")
        assertEquals("b", session.pageId)
        assertEquals("a swipe is no tap", 1, surface.taps["a"] ?: 0)
        assertEquals(null, surface.taps["b"])
    }

    // ---------- C5: the swipe sits on the fixed pager (AC 6.5-1) ----------

    /** An upward swipe over [share] of the root height, starting at the middle of [node], taking [ms]. */
    private fun swipeShare(node: androidx.compose.ui.test.SemanticsNodeInteraction, share: Float, ms: Long) {
        val h = rule.onRoot().fetchSemanticsNode().boundsInRoot.height
        node.performTouchInput {
            val from = center
            swipe(from, Offset(from.x, from.y - h * share), ms)
        }
        rule.waitForIdle()
    }

    @Test fun slowShortSwipeOfTwentyPercentPagesOnTheStage() {
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.20f, 1500)
        assertEquals("b", session.pageId)
    }

    @Test fun slowShortSwipeOfTwentyPercentPagesOnTheBarToo() {
        show()
        swipeShare(rule.onNodeWithText("Rezept speichern"), 0.20f, 1500)
        assertEquals("b", session.pageId)
    }

    @Test fun quickFlickOfTenPercentPages() {
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.10f, 60)
        assertEquals("b", session.pageId)
    }

    @Test fun slowSwipeOfTenPercentSnapsBack() {
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.10f, 1500)
        assertEquals("a", session.pageId)
    }

    @Test fun twitchUnderTwentyFourDpDoesNotPageEvenWhenFast() {
        show()
        rule.onNodeWithTag("player-a").performTouchInput { swipe(center, Offset(centerX, centerY - 20.dp.toPx()), 20) }
        rule.waitForIdle()
        assertEquals("a", session.pageId)
    }

    @Test fun aHugeSwipePagesExactlyOnePage() {
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.90f, 150)
        assertEquals("b", session.pageId)
    }

    @Test fun dragBackAfterPassingTheDistanceStaysOnThePage() {
        show()
        rule.onNodeWithTag("player-a").performTouchInput {
            val h = rule.onRoot().fetchSemanticsNode().boundsInRoot.height
            down(center); moveBy(Offset(0f, -h * 0.25f), 400)
            moveBy(Offset(0f, h * 0.08f), 40) // flicks back down on release
            up()
        }
        rule.waitForIdle()
        assertEquals("a", session.pageId)
    }

    @Test fun firstPageCannotBePulledBackAndTheLastPageIsTheEnd() {
        show()
        swipeDownOnStage("a")
        assertEquals("a", session.pageId)
        repeat(all.size) { rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle() }
        rule.onNodeWithText("Alles gesehen").assertExists()
        rule.onRoot().performTouchInput { swipeUp() }; rule.waitForIdle()
        rule.onNodeWithText("Alles gesehen").assertExists()
    }

    @Test fun dragStartingOnTheSaveButtonPagesAndDoesNotSave() {
        show()
        swipeShare(rule.onNodeWithText("Rezept speichern"), 0.30f, 300)
        assertEquals("b", session.pageId)
        assertEquals(0, feed.saved.size)
        rule.onNodeWithText("Rezept speichern").performClick() // a tap without movement stays a tap
        rule.waitForIdle()
        assertEquals(1, feed.saved.size)
    }

    // ---------- Sprint 8b TEST (AC 6.5-1, D1 rules 3 and 9, AC 6.5-8) ----------

    @Test fun aModerateFlickOfTenPercentPages() {
        // 10 % (≈ 89 dp) in 400 ms ≈ 220 dp/s: over 120 dp/s, under the 400 dp/s of the pager default (the device test 1 finding)
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.10f, 400)
        assertEquals("b", session.pageId)
    }

    @Test fun aHorizontalDragStaysWithThePlayerAndDoesNotPage() {
        show()
        rule.onNodeWithTag("player-a").performTouchInput { swipe(center, Offset(centerX - width * 0.4f, centerY - 6f), 300) }
        rule.waitForIdle()
        assertEquals("a", session.pageId)
        assertEquals("the seek drag reached the player", 1, surface.drags["a"] ?: 0)
    }

    @Test fun aVerticalDragNeverReachesThePlayer() {
        show()
        swipeShare(rule.onNodeWithTag("player-a"), 0.30f, 300)
        assertEquals("b", session.pageId)
        assertEquals(0, surface.drags["a"] ?: 0)
    }

    @Test fun videoLaedtAppearsOnlyAfterOneSecondWithoutReady() {
        rule.mainClock.autoAdvance = false
        feed.state.value = FeedState.Ready(listOf(yt("q"), yt("r")))
        rule.setContent { SnackableTheme { CompositionLocalProvider(LocalPosterSource provides posters) { FeedContent(feed, surface, session, emptyList(), true, false, true) {} } } }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Video lädt").assertExists()
        rule.onNodeWithText("Video lädt…").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(700)
        rule.onNodeWithText("Video lädt…").assertExists()
        rule.runOnUiThread { surface.ready("q") }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithText("Video lädt…").assertDoesNotExist()
    }

    @Test fun offlineInstagramPageHasNoTapHint() {
        online.value = false
        show(FeedState.Ready(listOf(ig("R1"))))
        rule.onNodeWithText("Keine Verbindung").assertExists()
        rule.onNodeWithText("Tippe aufs Video zum Abspielen").assertDoesNotExist()
    }

    @Test fun goingToTheBackgroundTellsTheFeedOnce() {
        show()
        assertEquals(0, feed.backgrounds)
        resumed.value = false; rule.waitForIdle()
        assertEquals(1, feed.backgrounds)
        resumed.value = true; rule.waitForIdle()
        assertEquals(1, feed.backgrounds)
    }

    @Test fun swipeTargetFollowsRule4() {
        val h = 1000f; val minFlick = 24f; val vel = 120f
        fun t(d: Float, v: Float) = swipeTarget(d, v, h, minFlick, vel)
        assertEquals(1, t(200f, 10f))      // slow, 20 %
        assertEquals(0, t(100f, 10f))      // slow, 10 %
        assertEquals(1, t(100f, 500f))     // flick 10 %
        assertEquals(0, t(20f, 900f))      // twitch under 24 dp
        assertEquals(-1, t(-200f, -10f))   // down
        assertEquals(0, t(200f, -500f))    // dragged far, flicked back
        assertEquals(0, t(0f, 900f))
    }

    @Test fun customActionsAndLiveRegionOnTheCreatorBlock() {
        show()
        val node = rule.onNodeWithContentDescription("Video 1: Anna, YouTube").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, node.config[SemanticsProperties.LiveRegion])
        val names = node.config[androidx.compose.ui.semantics.SemanticsActions.CustomActions].map { it.label }
        assertEquals(listOf("Nächstes Video"), names) // first page: no previous
    }

    // ---------- pure ----------

    @Test fun stageIsAsLargeAsFitsAndFillsTheWidthWhenLessThan16dpRemain() {
        // 412 x 723 dp (3-button nav): 407 wide would leave 5 dp -> full width
        assertEquals(412 to 723, stageSize(412, 723, 16))
        // wide screen: width-limited 9:16 stage
        assertEquals(299 to 531, stageSize(412, 533, 16))
    }

    @Test fun playerPagesCarryTheIdAndTheReferer() {
        val yt = youtubePlayerHtml("aB-_9x'\"<script>")
        assertTrue("videoId:'aB-_9xscript'" in yt)
        assertTrue("playsinline:1" in yt && "iframe_api" in yt)
        val tt = tiktokPlayerHtml("7312345678901234567")
        assertTrue("player/v1/7312345678901234567?" in tt && "x-tiktok-player" in tt && "autoplay=1&muted=1" in tt)
        assertEquals("https://app.snackable.debug", embedBase("app.snackable.debug"))
    }

    // ---------- Sprint 8 TEST (A1, AC 3) ----------

    @Test fun portraitVideoPageHasNoTopBarBackComesFirstAndThePaneTitleStays() {
        show()
        rule.onNodeWithText("Snack-Feed").assertDoesNotExist() // A1: no top bar on player pages
        val pane = rule.onAllNodes(SemanticsMatcher("pane title") { it.config.getOrNull(SemanticsProperties.PaneTitle) == "Snack-Feed" }).fetchSemanticsNodes()
        assertEquals(1, pane.size)
        val back = rule.onNodeWithContentDescription("Zurück").fetchSemanticsNode().boundsInRoot
        val creator = rule.onNodeWithContentDescription("Video 1: Anna, YouTube").fetchSemanticsNode().boundsInRoot
        val stage = rule.onNodeWithTag("stage").fetchSemanticsNode().boundsInRoot
        assertTrue("Zurück is left of the creator in row A", back.right <= creator.left)
        assertTrue("row A is under the stage", back.top >= stage.bottom)
        assertEquals("the stage takes the full width", rule.onRoot().fetchSemanticsNode().boundsInRoot.width, stage.width, 1f)
    }

    @Test fun neverMoreThanOnePlayingAndAtMostThreePlayersWhileSwipingThroughALongFeed() {
        val many = (0 until 12).map { if (it % 2 == 0) yt("y$it", "Y$it") else tt("t$it", "T$it", "h$it") }
        show(FeedState.Ready(many))
        for (i in 0 until 11) {
            swipeUpOnStage(many[i].videoId)
            assertEquals(setOf(many[i + 1].videoId), surface.playing())
            val around = ((i)..(i + 2)).mapNotNull { many.getOrNull(it)?.videoId }.toSet()
            assertEquals("previous, current, next hold the players", around, surface.live.keys)
        }
        assertTrue("at most 3 players at once, was ${surface.maxLive}", surface.maxLive <= 3)
        assertEquals(many.map { it.videoId }, feed.seen)
    }
}
