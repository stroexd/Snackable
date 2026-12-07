package app.snackable.feed

import app.snackable.FeedRepository
import app.snackable.FeedSources
import app.snackable.FeedState
import app.snackable.YOUTUBE_START_MS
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
            ttTimes += clock
            ttGate?.await()
            if (ttFails) throw HttpException(429)
            return ttHtml(handle)
        }
    }

    private var clock = 1_700_000_000_000L // moves with the 2 s pauses of the TikTok limit
    private val ttTimes = mutableListOf<Long>()

    private fun repo(name: String = "a", scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined), list: List<Creator> = creators, youtubeStartMs: Long = 4_000): FeedRepository {
        val sources = FeedSources(yt, tt, tmp.root.resolve("cache-$name.json"), now = { clock }, isOnline = { online }, sleep = { clock += it })
        return FeedRepository(
            list, sources, tmp.root.resolve("seen.json"), savedKeys = { saved }, save = { saveCalls += it; QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, isOnline = { online }, scope = scope, youtubeStartMs = youtubeStartMs,
        )
    }

    /** Waits (real time, at most 3 s) for [FeedState.Ready]: with a cap the start itself waits on a timer. */
    private fun awaitReady(r: FeedRepository): FeedRepository {
        r.items
        val end = System.nanoTime() + 3_000_000_000L
        while (r.items.value !is FeedState.Ready && System.nanoTime() < end) Thread.sleep(10)
        return r
    }

    private fun ready(r: FeedRepository) = (r.items.value as FeedState.Ready).items
    private fun noRepeat(items: List<FeedItem>) = items.zipWithNext().none { (a, b) -> a.creatorKey == b.creatorKey }

    private fun windowsOk(items: List<FeedItem>) = items.windowed(5) // AC 6.5-3 says 5, not whatever the constant says
        .all { w -> w.map { it.creatorKey }.toSet().size == w.size }

    @Test fun `start asks every youtube channel once, has the instagram reels and then exactly 3 tiktok creators`() {
        val items = ready(repo())
        assertEquals(yCreators.map { it.playlist }.toSet(), ytCalls.toSet())
        assertEquals(6, ytCalls.size)
        assertEquals(3, ttCalls.size) // §6.6 a: not all 6 (17)
        assertEquals(3, ttCalls.toSet().size)
        assertEquals(creators.size - 3, items.map { it.creatorKey }.toSet().size)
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

    private fun tiktokAhead(r: FeedRepository, current: FeedItem) =
        ready(r).dropWhile { it.videoId != current.videoId }.drop(1).count { it.platform == Platform.TIKTOK && !r.isSeen(it.videoId) }

    @Test fun `after the start exactly 3 tiktok requests, 2 s apart, the next one only when fewer than 5 unseen tiktok videos lie ahead (§6_6 a)`() {
        val r = repo()
        val items = ready(r)
        assertEquals(3, ttCalls.size)
        assertTrue(ttTimes.zipWithNext().all { (a, b) -> b - a >= 2_000 })
        val tiktok = items.filter { it.platform == Platform.TIKTOK }
        // viewing pages that leave 5 or more unseen TikTok videos ahead asks nobody
        items.take(3).forEach { r.markSeen(it.videoId) }
        assertTrue(tiktokAhead(r, items[2]) >= 5)
        assertEquals(3, ttCalls.size)
        // viewing on until fewer than 5 are ahead loads exactly one more creator
        val asked = ttCalls.size
        for (item in ready(r)) {
            r.markSeen(item.videoId)
            if (ttCalls.size > asked) break
        }
        assertEquals(4, ttCalls.size)
        assertTrue(tiktok.isNotEmpty())
        assertTrue(ttTimes.zipWithNext().all { (a, b) -> b - a >= 2_000 })
        // and the next one only after that creator's videos are used up, too
        for (item in ready(r)) r.markSeen(item.videoId)
        assertEquals(6, ttCalls.size) // only 6 creators exist in this test
        assertTrue(ttTimes.zipWithNext().all { (a, b) -> b - a >= 2_000 })
    }

    @Test fun `when the app goes to the background the loading stops, a shown page starts it again`() {
        val gate = CompletableDeferred<Unit>()
        ttGate = gate
        val r = repo()
        val early = ready(r)
        assertEquals(1, ttCalls.size) // the first TikTok creator is on its way
        r.background()
        gate.complete(Unit)
        assertEquals("the start loop ended after the request in flight", 1, ttCalls.size)
        early.forEach { r.markSeen(it.videoId) } // pages are shown again, in the end fewer than 5 TikTok videos are ahead
        assertTrue(ttCalls.size > 1)
    }

    @Test fun `the list under the pager only grows when more tiktok arrives`() {
        val r = repo()
        val items = ready(r)
        items.take(20).forEach { r.markSeen(it.videoId) }
        assertEquals(items.take(22), ready(r).take(22))
    }

    // ---------- §6.6 b: the 4 s cap for the YouTube start ----------

    @Test fun `the cap is 4 seconds`() = assertEquals(4_000L, YOUTUBE_START_MS)

    @Test fun `one youtube channel hangs, the feed is Ready at the cap with the others and instagram, the late one comes in behind page 2 (AC 6_5-2a)`() {
        val hang = CompletableDeferred<Unit>()
        ytGate = null
        val hanging = object : YoutubePlaylistSource {
            override suspend fun playlist(playlist: String): List<String> {
                if (playlist == "UUSH3") hang.await()
                return yt.playlist(playlist)
            }
        }
        val sources = FeedSources(hanging, tt, tmp.root.resolve("cache-cap.json"), now = { clock }, isOnline = { online }, sleep = { clock += it })
        val r = FeedRepository(creators, sources, tmp.root.resolve("seen-cap.json"), savedKeys = { saved }, save = { QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, isOnline = { online }, scope = CoroutineScope(Dispatchers.Unconfined), youtubeStartMs = 200)
        val started = System.nanoTime()
        awaitReady(r)
        val waited = (System.nanoTime() - started) / 1_000_000
        assertTrue("Ready after the cap, not after the hang ($waited ms)", r.items.value is FeedState.Ready && waited in 150..3_000)
        val early = ready(r)
        assertTrue(early.none { it.creatorHandle == "UC3" })
        assertTrue(early.any { it.platform == Platform.INSTAGRAM })
        assertEquals(5, early.filter { it.platform == Platform.YOUTUBE }.map { it.creatorKey }.toSet().size)
        hang.complete(Unit)
        eventually { ready(r).any { it.creatorHandle == "UC3" } } // the late publish may wait for the start's TikTok step on another thread
        val full = ready(r)
        assertEquals(early.take(2), full.take(2))
        assertTrue(full.any { it.creatorHandle == "UC3" })
        assertTrue(full.indexOfFirst { it.creatorHandle == "UC3" } >= 2)
        assertTrue(windowsOk(full))
    }

    @Test fun `nothing from youtube and instagram after the cap tiktok is asked until one answers, else Unavailable`() {
        val hang = CompletableDeferred<Unit>()
        ytGate = hang
        val r = awaitReady(repo(list = yCreators + tCreators, youtubeStartMs = 100))
        assertTrue(ready(r).all { it.platform == Platform.TIKTOK })
        hang.complete(Unit)
        eventually { ready(r).any { it.platform == Platform.YOUTUBE } }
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

    // ---------- Sprint 8b TEST 2 (§6.6) ----------

    private fun eventually(cond: () -> Boolean) {
        val end = System.nanoTime() + 3_000_000_000L
        while (!cond() && System.nanoTime() < end) Thread.sleep(10)
        assertTrue("condition not met within 3 s", cond())
    }

    private fun hangingRepo(name: String, hangOn: (String, Int) -> Boolean, gate: CompletableDeferred<Unit>, list: List<Creator> = creators): FeedRepository {
        val calls = HashMap<String, Int>()
        val src = object : YoutubePlaylistSource {
            override suspend fun playlist(playlist: String): List<String> {
                val n = synchronized(calls) { calls.merge(playlist, 1, Int::plus)!! }
                if (hangOn(playlist, n)) gate.await()
                return yt.playlist(playlist)
            }
        }
        val sources = FeedSources(src, tt, tmp.root.resolve("cache-$name.json"), now = { clock }, isOnline = { online }, sleep = { clock += it })
        return FeedRepository(list, sources, tmp.root.resolve("seen-$name.json"), savedKeys = { saved }, save = { QuickSaveResult.SAVED },
            now = { 1_700_000_000_000L }, isOnline = { online }, scope = CoroutineScope(Dispatchers.Unconfined), youtubeStartMs = 100)
    }

    @Test fun `a late youtube channel never moves pages that were shown (6_5-2a)`() {
        val hang = CompletableDeferred<Unit>()
        val r = awaitReady(hangingRepo("late", { p, _ -> p == "UUSH3" }, hang))
        // after the cap the start runs on on the timer's thread: wait until its 3 TikTok creators are in
        eventually { ready(r).map { it.creatorKey }.filter { it.startsWith("TIKTOK") }.toSet().size == 3 }
        for (i in 0 until 6) r.markSeen(ready(r)[i].videoId) // pages 1-6 shown (TikTok may come in meanwhile, behind them)
        val before = ready(r)
        assertTrue(before.none { it.creatorHandle == "UC3" })
        hang.complete(Unit)
        eventually { ready(r).any { it.creatorHandle == "UC3" } }
        val full = ready(r)
        assertEquals("current = page 6, the pager holds page 7 too", before.take(7), full.take(7))
        assertTrue(full.drop(7).any { it.creatorHandle == "UC3" })
        assertEquals("no video twice", full.size, full.map { it.key }.toSet().size)
    }

    @Test fun `a late channel of an earlier start is dropped after retry, no video comes twice`() {
        val hang = CompletableDeferred<Unit>()
        ttFails = true
        // first start: both channels hang past the cap, no Instagram -> TikTok refuses -> Unavailable
        // two channels: their hanging requests hold 2 of the 4 slots, the retry gets the other 2
        val r = hangingRepo("gen", { _, n -> n == 1 }, hang, list = yCreators.take(2) + tCreators)
        r.items
        val end = System.nanoTime() + 3_000_000_000L
        while (r.items.value !is FeedState.Unavailable && System.nanoTime() < end) Thread.sleep(10)
        assertEquals(FeedState.Unavailable, r.items.value)
        // retry: the channel answers at once now
        r.retry()
        awaitReady(r)
        val again = ready(r)
        assertEquals(2, again.map { it.creatorKey }.toSet().size)
        hang.complete(Unit) // the first start's request comes back late
        Thread.sleep(300) // a late publish would run on the timer's thread
        assertEquals(again, ready(r))
        assertEquals("no video twice", again.size, ready(r).map { it.key }.toSet().size)
    }

    @Test fun `tiktok is asked exactly at the first page with fewer than 5 unseen tiktok videos ahead, not earlier (§6_6 a)`() {
        val r = repo("edge")
        ready(r)
        assertEquals(3, ttCalls.size)
        var asked = false
        for (item in ready(r)) {
            val ahead = tiktokAhead(r, item)
            r.markSeen(item.videoId)
            if (ttCalls.size > 3) { assertTrue("asked with $ahead ahead", ahead < 5); asked = true; break }
            assertTrue("not asked with $ahead ahead", ahead >= 5)
        }
        assertTrue(asked)
    }
}
