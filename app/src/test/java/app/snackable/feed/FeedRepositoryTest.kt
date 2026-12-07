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
import kotlinx.coroutines.CompletableDeferred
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

    private val yCreators = (1..6).map { Creator(Platform.YOUTUBE, "Y$it", "UC$it", "UUSH$it") }
    private val tCreators = (1..6).map { Creator(Platform.TIKTOK, "T$it", "tt$it") }
    private val iCreators = (1..2).map { Creator(Platform.INSTAGRAM, "I$it", "ig$it", reels = (1..4).map { r -> "Reel${it}x$r" }) }
    private val creators = yCreators + tCreators + iCreators
    private val ytCalls = mutableListOf<String>()
    private val ttCalls = mutableListOf<String>()
    private var ttGate: CompletableDeferred<Unit>? = null
    private var ytGate: CompletableDeferred<Unit>? = null
    private var ytInFlight = 0
    private var ytPeak = 0
    private var ytFails = false
    private var ytTimesOut = false
    private var ttFails = false
    private var online = true
    private var saved = emptySet<String>()
    private val saveCalls = mutableListOf<String>()

    private fun ytIds(list: String) = (1..8).map { "${list.takeLast(1)}yyyyyyyyy$it".padEnd(11, 'y').take(11) }
    private fun ttHtml(handle: String): String {
        val n = handle.last()
        val entries = (1..8).joinToString(",") { """{"id":"77000000000000000${n}$it","coverUrl":"https://cdn.example/c/$handle/$it"}""" }
        return """<script id="__FRONTITY_CONNECT_STATE__" type="application/json">{"source":{"data":{"/embed/@$handle":{"videoList":[$entries]}}}}</script>"""
    }

    private val yt = object : YoutubePlaylistSource {
        override suspend fun playlist(playlist: String): List<String> {
            ytCalls += playlist
            ytGate?.let { ytInFlight++; ytPeak = maxOf(ytPeak, ytInFlight); it.await(); ytInFlight-- }
            if (ytFails) throw IOException("150")
            if (ytTimesOut) return withTimeout(0) { emptyList() }
            return ytIds(playlist)
        }
    }
    private val tt = object : TiktokEmbedSource {
        override suspend fun embedHtml(handle: String): String {
            ttCalls += handle
            ttGate?.await()
            if (ttFails) throw HttpException(429)
            return ttHtml(handle)
        }
    }

    private fun repo(name: String = "a", scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined), list: List<Creator> = creators): FeedRepository {
        val sources = FeedSources(yt, tt, tmp.root.resolve("cache-$name.json"), now = { 1_700_000_000_000L }, isOnline = { online }, sleep = {})
        return FeedRepository(
            list, sources, tmp.root.resolve("seen.json"), savedKeys = { saved }, save = { saveCalls += it; QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, isOnline = { online }, scope = scope,
        )
    }

    private fun ready(r: FeedRepository) = (r.items.value as FeedState.Ready).items
    private fun noRepeat(items: List<FeedItem>) = items.zipWithNext().none { (a, b) -> a.creatorKey == b.creatorKey }

    private fun windowsOk(items: List<FeedItem>) = items.windowed(5) // AC 6.5-3 says 5, not whatever the constant says
        .all { w -> w.map { it.creatorKey }.toSet().size == w.size }

    @Test fun `start asks every youtube channel once, has the instagram reels and then all tiktok creators`() {
        val items = ready(repo())
        assertEquals(yCreators.map { it.playlist }.toSet(), ytCalls.toSet())
        assertEquals(6, ytCalls.size)
        assertEquals(tCreators.map { it.id }.sorted(), ttCalls.sorted()) // each exactly once
        assertEquals(creators.size, items.map { it.creatorKey }.toSet().size)
        assertEquals(setOf(Platform.YOUTUBE, Platform.TIKTOK, Platform.INSTAGRAM), items.map { it.platform }.toSet())
        assertTrue(items.all { it.url.startsWith("https://www.youtube.com/shorts/") || it.url.startsWith("https://www.tiktok.com/@") || it.url.startsWith("https://www.instagram.com/reel/") })
    }

    @Test fun `instagram needs no request, its reels come from the creator list`() {
        val items = ready(repo(list = iCreators))
        assertEquals(emptyList<String>(), ytCalls)
        assertEquals(emptyList<String>(), ttCalls)
        assertEquals(8, items.size)
        assertTrue(noRepeat(items))
        assertTrue(items.all { it.platform == Platform.INSTAGRAM && it.url == "https://www.instagram.com/reel/${it.videoId}/" && it.key == "instagram:${it.videoId}" })
        assertTrue(items.all { it.posterUrl == null })
    }

    @Test fun `no creator twice within 5 pages and all platforms in the first 6 (AC 6_5-3)`() {
        val items = ready(repo())
        assertTrue(windowsOk(items))
        assertEquals(setOf(Platform.YOUTUBE, Platform.TIKTOK, Platform.INSTAGRAM), items.take(6).map { it.platform }.toSet())
        assertTrue(items.take(10).map { it.creatorKey }.toSet().size >= 8)
    }

    @Test fun `the first video is there before tiktok answered, tiktok comes in behind the first two pages`() {
        val gate = CompletableDeferred<Unit>()
        ttGate = gate
        val r = repo()
        val early = ready(r)
        assertTrue(early.none { it.platform == Platform.TIKTOK })
        assertEquals(1, ttCalls.size)
        gate.complete(Unit)
        val full = ready(r)
        assertEquals(early.take(2), full.take(2))
        assertTrue(full.take(6).any { it.platform == Platform.TIKTOK })
        assertTrue(full.size > early.size)
        assertTrue(windowsOk(full))
    }

    @Test fun `pages that were shown never move when tiktok arrives`() {
        val gate = CompletableDeferred<Unit>()
        ttGate = gate
        val r = repo()
        val early = ready(r)
        early.take(5).forEach { r.markSeen(it.videoId) } // current = page 5, the pager holds page 6 too (index 5)
        gate.complete(Unit)
        assertEquals(early.take(6), ready(r).take(6))
    }

    @Test fun `youtube and tiktok items carry their poster, instagram has none`() {
        val items = ready(repo())
        assertTrue(items.filter { it.platform == Platform.YOUTUBE }.all { it.posterUrl == "https://i.ytimg.com/vi/${it.videoId}/oardefault.jpg" })
        assertTrue(items.filter { it.platform == Platform.TIKTOK }.all { it.posterUrl!!.startsWith("https://cdn.example/c/${it.creatorHandle.drop(1)}/") })
        assertTrue(items.filter { it.platform == Platform.INSTAGRAM }.all { it.posterUrl == null })
    }

    @Test fun `a second start within 12 hours asks nobody again for youtube and tiktok`() {
        ready(repo("same"))
        val y = ytCalls.size
        val t = ttCalls.size
        ready(repo("same"))
        assertEquals(y, ytCalls.size)
        assertEquals(t, ttCalls.size)
    }

    @Test fun `saved videos do not appear in the feed`() {
        val probe = ready(repo("probe"))
        saved = setOf(probe[0].key, probe[1].key)
        val items = ready(repo("b"))
        assertFalse(items.any { it.key in saved })
    }

    @Test fun `seen videos move to the end the next time`() {
        val first = repo("c")
        val items = ready(first)
        items.take(3).forEach { first.markSeen(it.videoId) }
        val again = ready(repo("c"))
        val seenIds = items.take(3).map { it.videoId }.toSet()
        assertTrue(again.take(12).none { it.videoId in seenIds })
        assertTrue(windowsOk(again))
    }

    @Test fun `plenty unseen or not, the list under the pager only grows and tiktok is not asked twice`() {
        val r = repo()
        val items = ready(r)
        items.dropLast(4).forEach { r.markSeen(it.videoId) } // 4 unseen left: loadMore runs, nothing new is left
        assertEquals(6, ttCalls.size)
        assertEquals(items, ready(r).take(items.size))
    }

    @Test fun `a blocked youtube still gives a feed from tiktok`() {
        ytFails = true
        val items = ready(repo())
        assertTrue(items.isNotEmpty())
        assertTrue(items.none { it.platform == Platform.YOUTUBE })
        assertTrue(items.any { it.platform == Platform.TIKTOK })
    }

    @Test fun `tiktok refusing leaves youtube and instagram and asks TikTok only once`() {
        ttFails = true
        val r = repo()
        val items = ready(r)
        assertTrue(items.none { it.platform == Platform.TIKTOK })
        assertEquals(1, ttCalls.size)
    }

    @Test fun `all sources down is Unavailable, no connection is Offline, retry recovers`() {
        ytFails = true
        ttFails = true
        val r = repo(list = yCreators + tCreators)
        assertEquals(FeedState.Unavailable, r.items.value)
        online = false
        val offline = repo("d", list = yCreators + tCreators)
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
        assertTrue(items.none { it.platform == Platform.YOUTUBE })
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
        assertTrue(ready(repo()).size > 50)
    }

    // ---------- Sprint 8b TEST ----------

    @Test fun `the start asks the youtube feeds in parallel, 4 at a time, not one after the other (AC 6_5-2)`() {
        val gate = CompletableDeferred<Unit>()
        ytGate = gate
        val r = repo()
        r.items
        assertEquals("4 feeds in flight while none has answered", 4, ytPeak)
        assertEquals(FeedState.Loading, r.items.value)
        gate.complete(Unit)
        val items = ready(r)
        assertEquals(6, ytCalls.size)
        assertEquals(yCreators.map { "YOUTUBE:${it.id}" }.toSet(), items.filter { it.platform == Platform.YOUTUBE }.map { it.creatorKey }.toSet())
    }
}
