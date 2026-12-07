package app.snackable.feed

import app.snackable.FeedSources
import app.snackable.HOUR_MS
import app.snackable.TiktokEmbedSource
import app.snackable.YoutubePlaylistSource
import app.snackable.data.Creator
import app.snackable.data.Platform
import app.snackable.extract.HttpException
import app.snackable.fixture
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

/** Sprint 8 C1 / AC 7: cache and limits with a fixed clock and fake sources. No network. */
class FeedSourcesTest {
    @get:Rule val tmp = TemporaryFolder()

    private val ytCreator = Creator(Platform.YOUTUBE, "Chefkoch", "UC0OcMVmcGhW0pf5diXEgheA", "UUSH0OcMVmcGhW0pf5diXEgheA")
    private val ttA = Creator(Platform.TIKTOK, "Chefkoch", "chefkoch")
    private val ttB = Creator(Platform.TIKTOK, "Foodwerk", "foodwerk.de")

    private var time = 1_000_000_000L
    private var online = true
    private val sleeps = mutableListOf<Long>()
    private var ytCalls = 0
    private var ytResult: () -> List<String> = { List(40) { "yt%09d".format(it).take(11).padEnd(11, 'x') } }
    private var ttCalls = mutableListOf<String>()
    private var ttResult: (String) -> String = { fixture("tiktok_embed_chefkoch.html") }

    private val yt = object : YoutubePlaylistSource {
        override suspend fun playlist(playlist: String): List<String> { ytCalls++; return ytResult() }
    }
    private val tt = object : TiktokEmbedSource {
        override suspend fun embedHtml(handle: String): String { ttCalls += handle; return ttResult(handle) }
    }
    private fun sources() = FeedSources(yt, tt, tmp.root.resolve("feed_cache.json"), now = { time }, isOnline = { online }, sleep = { sleeps += it; time += it })

    @Test fun `youtube keeps at most 30 ids and serves them from the cache for 12 hours`() = runBlocking {
        val s = sources()
        val first = s.youtubeIds(ytCreator)
        assertEquals(30, first.ids!!.size)
        assertTrue(first.fetched)
        time += 11 * HOUR_MS
        assertFalse(s.youtubeIds(ytCreator).fetched)
        assertEquals(1, ytCalls)
        time += 2 * HOUR_MS
        assertTrue(s.youtubeIds(ytCreator).fetched)
        assertEquals(2, ytCalls)
        // the cache is a file: a new process (new FeedSources) uses it too
        time += HOUR_MS
        assertFalse(sources().youtubeIds(ytCreator).fetched)
        assertEquals(2, ytCalls)
    }

    @Test fun `a failing youtube channel is skipped for 24 hours`() = runBlocking {
        ytResult = { throw java.io.IOException("Fehler 150") }
        val s = sources()
        assertNull(s.youtubeIds(ytCreator).ids)
        time += 23 * HOUR_MS
        assertNull(s.youtubeIds(ytCreator).ids)
        assertEquals(1, ytCalls)
        time += 2 * HOUR_MS
        s.youtubeIds(ytCreator)
        assertEquals(2, ytCalls)
    }

    @Test fun `offline failures are not held against a youtube channel`() = runBlocking {
        online = false
        ytResult = { throw java.io.IOException("timeout") }
        val s = sources()
        assertNull(s.youtubeIds(ytCreator).ids)
        online = true
        s.youtubeIds(ytCreator)
        assertEquals(2, ytCalls)
    }

    @Test fun `tiktok gives only ids, once per creator per 24 hours`() = runBlocking {
        val s = sources()
        val a = s.tiktokIds(ttA)
        assertEquals(13, a.ids!!.size)
        assertEquals("7716492519785172246", a.ids!!.first())
        time += 23 * HOUR_MS
        assertFalse(s.tiktokIds(ttA).fetched)
        assertEquals(listOf("chefkoch"), ttCalls)
        time += 2 * HOUR_MS
        s.tiktokIds(ttA)
        assertEquals(listOf("chefkoch", "chefkoch"), ttCalls)
    }

    @Test fun `tiktok requests keep 2 seconds apart`() = runBlocking {
        val s = sources()
        s.tiktokIds(ttA)
        time += 500
        s.tiktokIds(ttB)
        assertEquals(listOf(1_500L), sleeps)
        time += 5_000
        s.tiktokIds(Creator(Platform.TIKTOK, "X", "x"))
        assertEquals(1, sleeps.size) // already far enough apart
        assertEquals(3, ttCalls.size)
    }

    @Test fun `429 or any 4xx rests tiktok for 24 hours, without retry`() = runBlocking {
        ttResult = { throw HttpException(429) }
        val s = sources()
        assertNull(s.tiktokIds(ttA).ids)
        assertNull(s.tiktokIds(ttB).ids)
        assertEquals(listOf("chefkoch"), ttCalls)
        time += 23 * HOUR_MS
        assertNull(s.tiktokIds(ttB).ids)
        assertEquals(1, ttCalls.size)
        // the rest is a file too
        assertNull(sources().tiktokIds(ttB).ids)
        assertEquals(1, ttCalls.size)
        time += 2 * HOUR_MS
        ttResult = { fixture("tiktok_embed_chefkoch.html") }
        assertEquals(13, sources().tiktokIds(ttB).ids!!.size)
        assertEquals(2, ttCalls.size)
    }

    @Test fun `a page without the data (captcha, changed layout) rests tiktok for 24 hours`() = runBlocking {
        ttResult = { "<html>captcha</html>" }
        val s = sources()
        assertNull(s.tiktokIds(ttA).ids)
        assertNull(s.tiktokIds(ttB).ids)
        assertEquals(1, ttCalls.size)
        assertTrue(s.tiktokRestUntil() > time)
    }

    @Test fun `a fresh cache means no request even while tiktok rests`() = runBlocking {
        val s = sources()
        s.tiktokIds(ttA)
        ttResult = { throw HttpException(403) }
        time += HOUR_MS
        s.tiktokIds(ttB) // rests now
        assertEquals(13, s.tiktokIds(ttA).ids!!.size)
        assertEquals(2, ttCalls.size)
    }

    @Test fun `a server error or a lost connection does not rest tiktok`() = runBlocking {
        ttResult = { throw HttpException(503) }
        val s = sources()
        assertNull(s.tiktokIds(ttA).ids)
        ttResult = { throw IOException("Unable to resolve host") }
        assertNull(s.tiktokIds(ttB).ids)
        assertEquals(0L, s.tiktokRestUntil())
    }

    // ---------- Sprint 8b C1/C4 ----------

    @Test fun `at most 4 youtube requests run at the same time`() = runBlocking {
        // Default dispatcher = several threads: the counters must be atomic, a plain ++ lost updates (TEST 8b: flaky, peak 3 or 5)
        val running = java.util.concurrent.atomic.AtomicInteger()
        val maxSeen = java.util.concurrent.atomic.AtomicInteger()
        val slow = object : YoutubePlaylistSource {
            override suspend fun playlist(playlist: String): List<String> {
                val now = running.incrementAndGet(); maxSeen.accumulateAndGet(now, ::maxOf)
                kotlinx.coroutines.delay(200)
                running.decrementAndGet()
                return listOf("abcdefghijk")
            }
        }
        val s = FeedSources(slow, tt, tmp.root.resolve("p.json"), now = { time }, sleep = {})
        kotlinx.coroutines.coroutineScope {
            (1..12).map { n -> async(kotlinx.coroutines.Dispatchers.Default) { s.youtubeIds(Creator(Platform.YOUTUBE, "C$n", "UC$n", "UUSH$n")) } }
                .awaitAll().forEach { assertEquals(listOf("abcdefghijk"), it.ids) }
        }
        assertEquals(4, maxSeen.get())
    }

    @Test fun `a feed without any id rests the channel for 24 hours like an error`() = runBlocking {
        ytResult = { emptyList() }
        val s = sources()
        assertNull(s.youtubeIds(ytCreator).ids)
        time += 23 * HOUR_MS
        assertNull(s.youtubeIds(ytCreator).ids)
        assertEquals(1, ytCalls)
    }

    @Test fun `an http error of the feed rests that channel only`() = runBlocking {
        val other = Creator(Platform.YOUTUBE, "B", "UCb", "UUSHb")
        val s = FeedSources(object : YoutubePlaylistSource {
            override suspend fun playlist(playlist: String) = if (playlist == "UUSHb") throw HttpException(404) else listOf("abcdefghijk")
        }, tt, tmp.root.resolve("q.json"), now = { time }, sleep = {})
        assertNull(s.youtubeIds(other).ids)
        assertEquals(listOf("abcdefghijk"), s.youtubeIds(ytCreator).ids)
    }

    @Test fun `the tiktok cover urls are kept in the 24 hour cache, also for a new process`() = runBlocking {
        val first = sources().tiktokIds(ttA)
        assertEquals("https://p19-common-sign.tiktokcdn-us.com/tos-no1a-p-0037-no/cover-b", first.covers["7716492519785172246"])
        assertEquals(2, first.covers.size)
        time += HOUR_MS
        val again = sources().tiktokIds(ttA)
        assertFalse(again.fetched)
        assertEquals(first.covers, again.covers)
        assertEquals(1, ttCalls.size)
    }

    @Test fun `sources log count and duration per fetch`() = runBlocking {
        val lines = mutableListOf<String>()
        val s = FeedSources(yt, tt, tmp.root.resolve("l.json"), now = { time }, sleep = {}, log = { lines += it })
        s.youtubeIds(ytCreator)
        s.tiktokIds(ttA)
        assertEquals(listOf("YouTube Chefkoch: 30 IDs in 0 ms", "TikTok @chefkoch: 13 IDs in 0 ms"), lines)
    }

    // ---------- Sprint 8 TEST ----------

    @Test fun `a youtube timeout counts as a failed channel and does not cancel the caller`() = runBlocking {
        // withTimeout throws TimeoutCancellationException, a CancellationException: rethrown, it silently ended the whole batch
        ytResult = { runBlocking { withTimeout(0) { emptyList<String>() } } }
        val s = sources()
        val p = s.youtubeIds(ytCreator)
        assertNull(p.ids)
        assertTrue(p.fetched)
        time += HOUR_MS
        s.youtubeIds(ytCreator)
        assertEquals("the channel rests 24 h", 1, ytCalls)
    }

    @Test fun `a tiktok creator is asked at most once in 24 hours, also after a server error`() = runBlocking {
        ttResult = { throw HttpException(503) }
        assertNull(sources().tiktokIds(ttA).ids)
        time += HOUR_MS
        ttResult = { fixture("tiktok_embed_chefkoch.html") }
        sources().tiktokIds(ttA) // a new process an hour later
        assertEquals(listOf("chefkoch"), ttCalls)
        time += 24 * HOUR_MS
        assertEquals(13, sources().tiktokIds(ttA).ids!!.size)
        assertEquals(2, ttCalls.size)
    }

    @Test fun `offline a tiktok failure is not counted against the creator`() = runBlocking {
        online = false
        ttResult = { throw IOException("Unable to resolve host") }
        assertNull(sources().tiktokIds(ttA).ids)
        online = true
        ttResult = { fixture("tiktok_embed_chefkoch.html") }
        assertEquals(13, sources().tiktokIds(ttA).ids!!.size)
        assertEquals(2, ttCalls.size)
    }

    @Test fun `tiktok requests keep 2 seconds apart across creators, also from the first to the second`() = runBlocking {
        val s = sources()
        s.tiktokIds(ttA)
        s.tiktokIds(ttB)
        assertEquals(listOf(2_000L), sleeps)
    }
}
