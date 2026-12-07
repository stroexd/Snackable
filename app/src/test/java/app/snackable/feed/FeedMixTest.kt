package app.snackable.feed

import app.snackable.data.Creator
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.dayOrder
import app.snackable.data.instagramFeedItem
import app.snackable.data.mixFeed
import app.snackable.data.parseCreators
import app.snackable.data.spread
import app.snackable.data.tiktokFeedItem
import app.snackable.data.youtubeFeedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Sprint 8 C1: order of the feed (Entscheidung §2) and the curated list (§4). All pure. */
class FeedMixTest {
    private val yt = (1..6).map { Creator(Platform.YOUTUBE, "Y$it", "UC$it", "UUSH$it") }
    private val tt = (1..6).map { Creator(Platform.TIKTOK, "T$it", "t$it") }
    private fun group(c: Creator, n: Int) = (1..n).map { i ->
        val id = "${c.id}-%02d".format(i)
        if (c.platform == Platform.YOUTUBE) youtubeFeedItem(c, id) else tiktokFeedItem(c, id)
    }
    private fun noRepeat(items: List<FeedItem>) = items.zipWithNext().none { (a, b) -> a.creatorKey == b.creatorKey }
    private fun handles(items: List<FeedItem>) = items.map { it.creatorHandle.trimStart('@') }

    @Test fun `day order is the same for one day and differs between days`() {
        assertEquals(dayOrder(yt, 20_000), dayOrder(yt, 20_000))
        assertEquals(yt.toSet(), dayOrder(yt, 20_000).toSet())
        assertTrue((20_001L..20_030L).any { dayOrder(yt, it) != dayOrder(yt, 20_000) })
    }

    private val ig = (1..2).map { Creator(Platform.INSTAGRAM, "I$it", "ig$it", reels = listOf("Reel${it}aaaa", "Reel${it}bbbb")) }
    private fun igGroup(c: Creator) = c.reels.map { instagramFeedItem(c, it) }
    private fun windowsOk(items: List<FeedItem>) = items.windowed(5).all { w -> w.map { it.creatorKey }.toSet().size == w.size }

    @Test fun `spread lets the platforms take turns and keeps each creator newest first`() {
        val out = spread(listOf(group(yt[0], 3), group(yt[1], 3), group(tt[0], 3), group(tt[1], 3), igGroup(ig[0]), igGroup(ig[1])))
        assertEquals(listOf(Platform.YOUTUBE, Platform.TIKTOK, Platform.INSTAGRAM), out.take(3).map { it.platform })
        assertEquals(listOf(Platform.YOUTUBE, Platform.TIKTOK, Platform.INSTAGRAM), out.drop(3).take(3).map { it.platform })
        assertEquals(listOf("UC1-01", "UC1-02"), out.filter { it.creatorHandle == "UC1" }.map { it.videoId }.take(2))
    }

    @Test fun `spread never repeats a creator within 5 pages once 5 creators delivered, and keeps all creators in`() {
        val groups = yt.map { group(it, 15) } + tt.map { group(it, 10) } + ig.map(::igGroup)
        val out = spread(groups)
        assertTrue(windowsOk(out))
        assertEquals(14, out.map { it.creatorKey }.toSet().size)
        assertTrue(out.size > 100)
        assertEquals(3, out.take(6).map { it.platform }.toSet().size) // all three platforms in the first 6
    }

    @Test fun `spread respects the pages before it and the shown order is untouched`() {
        val before = listOf(youtubeFeedItem(yt[0], "a"), tiktokFeedItem(tt[0], "7700000000000000001"))
        val out = spread(yt.map { group(it, 4) } + tt.map { group(it, 4) }, recent = before)
        assertTrue(windowsOk(before + out))
    }

    @Test fun `with fewer than 5 creators the window shrinks, a lone creator never follows itself`() {
        assertEquals(10, spread(listOf(group(yt[0], 5), group(tt[0], 5))).size)
        assertTrue(spread(listOf(group(yt[0], 5), group(tt[0], 2))).zipWithNext().none { (a, b) -> a.creatorKey == b.creatorKey })
        assertEquals(1, spread(listOf(group(yt[0], 5))).size)
    }

    @Test fun `instagram items use the canonical reel link, the handle with at, no poster`() {
        val item = instagramFeedItem(ig[0], "Dgpzt0RRZ1K")
        assertEquals("https://www.instagram.com/reel/Dgpzt0RRZ1K/", item.url)
        assertEquals("@ig1", item.creatorHandle)
        assertEquals("instagram:Dgpzt0RRZ1K", item.key)
        assertEquals(null, item.posterUrl)
    }

    @Test fun `a youtube item has the 9 to 16 poster, a feed item without poster still builds the old way`() {
        assertEquals("https://i.ytimg.com/vi/abc123XYZ_-/oardefault.jpg", youtubeFeedItem(yt[0], "abc123XYZ_-").posterUrl)
        assertEquals(null, FeedItem(Platform.YOUTUBE, "a", "u", "n", "h").posterUrl)
    }

    @Test fun `creators json parses instagram entries, drops bad codes, duplicates and entries without reels`() {
        val all = parseCreators("""[
          {"platform":"instagram","name":"Chefkoch","handle":"@chefkoch","reels":["Dgpzt0RRZ1K","Dgpzt0RRZ1K","x y","DgpG6nzg1m4"]},
          {"platform":"instagram","name":"Leer","handle":"leer","reels":[]},
          {"platform":"instagram","name":"Ohne","handle":"ohne"},
          {"platform":"instagram","name":"Ohne Handle","reels":["Dgpzt0RRZ1K"]},
          {"platform":"hinweis","name":"x"}]""")
        assertEquals(1, all.size)
        assertEquals(Creator(Platform.INSTAGRAM, "Chefkoch", "chefkoch", reels = listOf("Dgpzt0RRZ1K", "DgpG6nzg1m4")), all[0])
        assertEquals("INSTAGRAM:chefkoch", all[0].key)
    }

    @Test fun `saved videos are left out, seen ones go to the end`() {
        val a = group(yt[0], 3)
        val b = group(tt[0], 3)
        val others = listOf(yt[1], yt[2], tt[1], tt[2]).map { group(it, 3) }
        val out = mixFeed(listOf(a, b) + others, saved = setOf(a[0].key), seen = setOf(b[0].videoId))
        assertFalse(out.any { it.key == a[0].key })
        val seenAt = out.indexOfFirst { it.videoId == b[0].videoId }
        assertTrue(seenAt > 0)
        assertTrue(out.drop(seenAt).all { it.videoId == b[0].videoId })
        assertTrue(windowsOk(out))
    }

    @Test fun `videos that are already in the feed are not added again`() {
        val a = group(yt[0], 3)
        val skip = setOf(a[0].key, a[1].key)
        val out = mixFeed(listOf(a, group(tt[0], 2)), emptySet(), emptySet(), skip = skip)
        assertFalse(out.any { it.key in skip })
    }

    @Test fun `curated list holds 17 youtube, 17 tiktok and the K1 instagram creators with at least 45 reels`() {
        val all = parseCreators(File("src/main/assets/creators.json").readText())
        assertEquals(17, all.count { it.platform == Platform.YOUTUBE })
        assertEquals(17, all.count { it.platform == Platform.TIKTOK })
        val insta = all.filter { it.platform == Platform.INSTAGRAM }
        assertTrue(insta.size >= 8) // K1: mindestens 8 Creator
        val codes = insta.flatMap { it.reels }
        assertTrue(codes.size >= 45) // K1: 50 kuratiert, 5 ohne Video in der Embed-Karte entfernt (TEST-Befund)
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(insta.all { c -> c.reels.isNotEmpty() && !c.id.startsWith("@") })
        assertEquals(34 + insta.size, all.size) // the "hinweis" entry with the format is no creator
        assertFalse(all.any { it.platform == Platform.YOUTUBE && it.name == "Fitnesskoch Tim" })
        assertTrue(all.filter { it.platform == Platform.YOUTUBE }.all { it.playlist == "UUSH" + it.id.drop(2) })
        assertEquals(all.size, all.map { it.key }.toSet().size)
    }

    // ---------- Sprint 8b TEST (AC 6.5-3) ----------

    @Test fun `in 300 random mixes with at least 5 creators no window of 5 pages has a creator twice`() {
        val rnd = java.util.Random(8)
        val pool = yt + tt + ig
        repeat(300) {
            val creators = pool.shuffled(rnd).take(5 + rnd.nextInt(pool.size - 4))
            val groups = creators.map { c -> if (c.platform == Platform.INSTAGRAM) igGroup(c).take(1 + rnd.nextInt(2)) else group(c, 1 + rnd.nextInt(12)) }
            val out = spread(groups)
            assertTrue("mix $it: ${out.map { o -> o.creatorKey }}", windowsOk(out))
        }
    }
}
