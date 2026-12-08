package app.snackable.ui

import app.snackable.FeedLog
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FeedPlayerTest {
    @Test fun readyTimeoutIs15Seconds() = assertEquals(15_000L, READY_TIMEOUT_MS)

    @Test fun instagramPageEmbedsTheOfficialReelPlayer() {
        val html = instagramPlayerHtml("DAbC-d_ef12")
        assertTrue(html.contains("""src="https://www.instagram.com/reel/DAbC-d_ef12/embed/""""))
        assertFalse("no caption variant", html.contains("captioned"))
        assertFalse("no autoplay", html.contains("autoplay=1"))
        // ready: MEASURE / LOADING from instagram.com, or the iframe load
        assertTrue(html.contains("'MEASURE'") && html.contains("'LOADING'"))
        assertTrue(html.contains("e.origin!=='https://www.instagram.com'"))
        assertTrue(html.contains("addEventListener('load',ready)"))
        // pause = reload, only after the page was current
        assertTrue(html.contains("if(S.play){cur=true}else if(cur){cur=false;F.setAttribute('src',F.getAttribute('src'))}"))
        assertTrue(html.contains("Snack.event('ready')"))
    }

    @Test fun instagramCardIsCentredScaledAndNotCropped() {
        val html = instagramPlayerHtml("abc")
        assertTrue(html.contains("Math.min(540,Math.max(326,W))"))
        assertTrue(html.contains("Math.min(1,W/w,B/h)"))
        assertTrue(html.contains("transform-origin:top left") && html.contains("scale("))
        assertTrue(html.contains("(W-w*s)/2") && html.contains("(B-h*s)/2"))
        assertTrue("height from MEASURE", html.contains("d.details.height"))
        assertTrue(html.contains("background:#17110D"))
    }

    @Test fun instagramCodeIsSanitised() {
        val html = instagramPlayerHtml("ab\"><script>x")
        assertFalse(html.contains("<script>x"))
        assertTrue(html.contains("/reel/abscriptx/embed/"))
    }

    @Test fun playerHtmlPicksThePagePerPlatform() {
        fun item(p: Platform) = FeedItem(p, "abc", "u", "n", "h")
        assertTrue(playerHtml(item(Platform.INSTAGRAM)).contains("instagram.com/reel/abc/embed/"))
        assertTrue(playerHtml(item(Platform.TIKTOK)).contains("tiktok.com/player/v1/abc"))
        assertTrue(playerHtml(item(Platform.YOUTUBE)).contains("iframe_api"))
        assertTrue(playerHtml(item(Platform.TIKTOK)).contains("autoplay=1&muted=1"))
    }

    @Test fun externalNavigationOnlyToThePlatforms() {
        listOf(
            "https://www.youtube.com/shorts/abc", "https://youtube.com/watch?v=1", "https://youtu.be/abc",
            "https://www.tiktok.com/@ben/video/1", "https://vm.tiktok.com/x", "https://www.instagram.com/chefkoch/", "https://instagram.com/reel/x/",
        ).forEach { assertNotNull(it, externalTarget(it)) }
        listOf(
            "https://evil.com/", "https://youtube.com.evil.com/", "https://notyoutube.com/", "https://evil.com/?u=https://youtube.com",
            "javascript:alert(1)", "intent://x#Intent;end", "file:///etc/passwd", "about:blank", "", null,
        ).forEach { assertNull(it, externalTarget(it)) }
    }

    @Test fun feedLogKeepsTheLast300LinesWithTimeStamp() {
        FeedLog.clear()
        repeat(350) { FeedLog.add("zeile $it") }
        val lines = FeedLog.lines()
        assertEquals(300, lines.size)
        assertTrue(lines.first().endsWith("zeile 50"))
        assertTrue(lines.last().endsWith("zeile 349"))
        assertTrue(Regex("""^\d\d:\d\d:\d\d\.\d{3} zeile 349$""").matches(lines.last()))
    }

    @Test fun feedLogIsThreadSafe() {
        FeedLog.clear()
        (1..4).map { t -> Thread { repeat(200) { FeedLog.add("t$t-$it") } } }.onEach { it.start() }.forEach { it.join() }
        assertEquals(300, FeedLog.lines().size)
    }

    // ---------- Sprint 8b TEST (AC 6.5-5) ----------

    @Test fun tiktokAppliesSoundAndPlayAtReadyAndNeverWaitsForAReadyWithoutAutoplay() {
        val html = tiktokPlayerHtml("7312345678901234567")
        assertTrue(html.contains("autoplay=1&muted=1"))
        assertFalse(html.contains("autoplay=0"))
        // at ready: what was asked for (S) is sent: mute/unMute, play/pause
        assertTrue(html.contains("if(d.type==='onPlayerReady'){S.ready=true;Snack.event('ready');apply()}"))
        // only the page asked to play gets sound; a neighbour stays muted
        assertTrue(html.contains("function apply(){if(!S.ready)return;send(S.play&&!S.mute?'unMute':'mute');send(S.play?'play':'pause')}"))
        // the autoplay starts a paused neighbour again after ready (Chromium, TEST 8b): it is paused whenever it reports playing
        assertTrue(html.contains("else if(d.type==='onStateChange'&&d.value===1&&!S.play&&!held){held=true;send('pause')}"))
        assertTrue(html.contains("Snack.event('error:'+JSON.stringify(d.value))"))
    }

    @Test fun youtubeAppliesAtReadyAndReportsErrors() {
        val html = youtubePlayerHtml("abcdefghijk")
        assertTrue(html.contains("onReady:function(){S.ready=true;Snack.event('ready');apply()}"))
        assertTrue(html.contains("onError:function(e){Snack.event('error:'+e.data)}"))
        assertTrue(html.contains("if(S.mute)P.mute();else P.unMute();if(S.play)P.playVideo();else P.pauseVideo()"))
    }

    @Test fun instagramCallsNoPlayerApi() {
        val html = instagramPlayerHtml("abc")
        assertFalse("no player API is called", html.contains("postMessage"))
    }
}
