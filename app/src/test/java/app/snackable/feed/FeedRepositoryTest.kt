package app.snackable.feed

import app.snackable.FeedRepository
import app.snackable.FeedSources
import app.snackable.FeedState
import app.snackable.QuickSaveResult
import app.snackable.TiktokEmbedSource
import app.snackable.YoutubePlaylistSource
import app.snackable.data.Creator
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.youtubeFeedItem
import app.snackable.extract.HttpException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.CoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

/** Sprint 8 C1: the repository with fake sources (nothing real is loaded). Unconfined scope: the fakes never suspend, so loads run on the spot. */
class FeedRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    private val creators = (1..6).map { Creator(Platform.YOUTUBE, "Y$it", "UC$it", "UUSH$it") } +
        (1..6).map { Creator(Platform.TIKTOK, "T$it", "tt$it") }
    private val ytCalls = mutableListOf<String>()
    private val ttCalls = mutableListOf<String>()
    private var ytFails = false
    private var ytTimesOut = false
    private var ttFails = false
    private var online = true
    private var saved = emptySet<String>()
    private val saveCalls = mutableListOf<String>()

    private fun ytIds(list: String) = (1..8).map { "${list.takeLast(1)}yyyyyyyyy$it".padEnd(11, 'y').take(11) }
    private fun ttHtml(handle: String): String {
        val n = handle.last()
        val entries = (1..8).joinToString(",") { """{"id":"77000000000000000${n}$it"}""" }
        return """<script id="__FRONTITY_CONNECT_STATE__" type="application/json">{"source":{"data":{"/embed/@$handle":{"videoList":[$entries]}}}}</script>"""
    }

    private val yt = object : YoutubePlaylistSource {
        override suspend fun playlist(playlist: String): List<String> {
            ytCalls += playlist
            if (ytFails) throw IOException("150")
            if (ytTimesOut) return withTimeout(0) { emptyList() }
            return ytIds(playlist)
        }
    }
    private val tt = object : TiktokEmbedSource {
        override suspend fun embedHtml(handle: String): String {
            ttCalls += handle
            if (ttFails) throw HttpException(429)
            return ttHtml(handle)
        }
    }

    private fun repo(name: String = "a", scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)): FeedRepository {
        val sources = FeedSources(yt, tt, tmp.root.resolve("cache-$name.json"), now = { 1_700_000_000_000L }, isOnline = { online }, sleep = {})
        return FeedRepository(
            creators, sources, tmp.root.resolve("seen.json"), savedKeys = { saved }, save = { saveCalls += it; QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, isOnline = { online }, scope = scope,
        )
    }

    private fun ready(r: FeedRepository) = (r.items.value as FeedState.Ready).items
    private fun noRepeat(items: List<FeedItem>) = items.zipWithNext().none { (a, b) -> a.creatorKey == b.creatorKey }

    @Test fun `start loads 3 creators per platform, mixed, never the same creator twice`() {
        val r = repo()
        val items = ready(r)
        assertEquals(3, ytCalls.size)
        assertEquals(3, ttCalls.size)
        assertEquals(48, items.size)
        assertTrue(noRepeat(items))
        assertEquals(setOf(Platform.YOUTUBE, Platform.TIKTOK), items.take(2).map { it.platform }.toSet()) // alternating
        assertEquals(6, items.map { it.creatorKey }.toSet().size)
        assertTrue(items.all { it.url.startsWith("https://www.youtube.com/shorts/") || it.url.startsWith("https://www.tiktok.com/@") })
    }

    @Test fun `the first videos come from all start creators, not only the first two (device test 1)`() {
        val items = ready(repo())
        assertEquals(6, items.take(6).map { it.creatorKey }.toSet().size)
    }

    @Test fun `the rest of the start batch never moves the current or the next page`() {
        val r = FeedRepository(
            creators, FeedSources(yt, tt, tmp.root.resolve("cache-s.json"), now = { 1_700_000_000_000L }, isOnline = { true }, sleep = {}),
            tmp.root.resolve("seen-s.json"), savedKeys = { emptySet() }, save = { QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, scope = CoroutineScope(Dispatchers.Unconfined),
        )
        val first = ready(r).take(2)
        assertEquals(first, ready(r).take(2))
    }

    @Test fun `saved videos do not appear in the feed`() {
        val probe = ready(repo("probe"))
        saved = setOf(probe[0].key, probe[1].key)
        val items = ready(repo("b"))
        assertFalse(items.any { it.key in saved })
        assertEquals(46, items.size)
    }

    @Test fun `seen videos move to the end the next time`() {
        val first = repo("c")
        val items = ready(first)
        items.take(3).forEach { first.markSeen(it.videoId) }
        val again = ready(repo("c"))
        // The start comes in batches (first creator per platform at once, the rest right after), so seen videos move to
        // the end of their batch (or drop out with the round-robin rest), never in front.
        val seenIds = items.take(3).map { it.videoId }.toSet()
        assertTrue(again.take(6).none { it.videoId in seenIds })
        assertTrue(noRepeat(again))
    }

    @Test fun `with fewer than 5 unseen videos left the next creators are loaded`() {
        val r = repo()
        val items = ready(r)
        assertEquals(3, ytCalls.size)
        items.dropLast(4).forEach { r.markSeen(it.videoId) } // 4 unseen left
        assertEquals(4, ytCalls.size)
        assertEquals(4, ttCalls.size)
        val grown = ready(r)
        assertEquals(items.size + 16, grown.size)
        assertEquals(items, grown.take(items.size)) // the list under the pager only grows
        assertTrue(noRepeat(grown))
    }

    @Test fun `no new load while plenty is unseen`() {
        val r = repo()
        val items = ready(r)
        items.take(10).forEach { r.markSeen(it.videoId) }
        assertEquals(3, ytCalls.size)
    }

    @Test fun `a blocked youtube still gives a feed from tiktok`() {
        ytFails = true
        val items = ready(repo())
        assertTrue(items.isNotEmpty())
        assertTrue(items.all { it.platform == Platform.TIKTOK })
    }

    @Test fun `tiktok refusing leaves youtube and asks TikTok only once`() {
        ttFails = true
        val r = repo()
        val items = ready(r)
        assertTrue(items.all { it.platform == Platform.YOUTUBE })
        assertEquals(1, ttCalls.size)
    }

    @Test fun `all sources down is Unavailable, no connection is Offline, retry recovers`() {
        ytFails = true
        ttFails = true
        val r = repo()
        assertEquals(FeedState.Unavailable, r.items.value)
        online = false
        val offline = repo("d")
        assertEquals(FeedState.Offline, offline.items.value)
        online = true
        ytFails = false
        ttFails = false
        offline.retry()
        assertTrue(offline.items.value is FeedState.Ready)
    }

    @Test fun `saveFromFeed hands the share link to the recipe store`() {
        val r = repo()
        assertEquals(QuickSaveResult.SAVED, r.saveFromFeed(youtubeFeedItem(creators[0], "abcdefghijk")))
        assertEquals(listOf("https://www.youtube.com/shorts/abcdefghijk"), saveCalls)
    }

    // ---------- Sprint 8 TEST ----------

    /** Runs what is launched only when asked to: shows what the caller does itself and what it hands off. */
    private class Manual : CoroutineDispatcher() {
        val queue = ArrayDeque<Runnable>()
        override fun dispatch(context: CoroutineContext, block: Runnable) { queue += block }
        fun runAll() { while (queue.isNotEmpty()) queue.removeFirst().run() }
    }

    @Test fun `a youtube channel that times out does not leave the feed loading forever`() {
        ytTimesOut = true
        val r = repo()
        val items = ready(r)
        assertTrue(items.isNotEmpty())
        assertTrue(items.all { it.platform == Platform.TIKTOK })
    }

    @Test fun `markSeen writes seen json off the caller thread, the newest list wins, no temp file is left`() {
        val manual = Manual()
        val r = repo(scope = CoroutineScope(manual))
        r.items
        manual.runAll()
        val items = ready(r)
        val file = tmp.root.resolve("seen.json")
        r.markSeen(items[0].videoId)
        assertFalse("no disk write on the caller (main) thread", file.exists() && items[0].videoId in file.readText())
        r.markSeen(items[1].videoId)
        manual.runAll()
        val text = file.readText()
        assertTrue(items[0].videoId in text && items[1].videoId in text)
        assertEquals(listOf("seen.json"), tmp.root.list()!!.filter { it.startsWith("seen") })
        assertTrue(r.isSeen(items[1].videoId))
    }

    @Test fun `the seen list keeps at most 2000 ids, the newest`() {
        val r = repo()
        ready(r)
        (1..2005).forEach { r.markSeen("v$it") }
        val again = repo("e")
        assertFalse(again.isSeen("v5"))
        assertTrue(again.isSeen("v6"))
        assertTrue(again.isSeen("v2005"))
    }

    @Test fun `a broken seen file is ignored`() {
        tmp.root.resolve("seen.json").writeText("[\"abc\", kaputt")
        val items = ready(repo())
        assertEquals(48, items.size)
    }
}
