package app.snackable.feed

import app.snackable.data.Creator
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.dayOrder
import app.snackable.data.interleave
import app.snackable.data.mixFeed
import app.snackable.data.parseCreators
import app.snackable.data.roundRobin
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

    @Test fun `interleave alternates platforms and appends the rest`() {
        assertEquals(listOf(1, 10, 2, 20, 3), interleave(listOf(1, 2, 3), listOf(10, 20)))
    }

    @Test fun `round robin takes one video per creator in turn, newest first, never the same creator twice`() {
        val out = roundRobin(listOf(group(yt[0], 3), group(tt[0], 3), group(yt[1], 3)))
        assertEquals(listOf("UC1", "t1", "UC2", "UC1", "t1", "UC2", "UC1", "t1", "UC2"), handles(out))
        assertEquals("UC1-01", out[0].videoId) // newest of each creator first
        assertTrue(noRepeat(out))
    }

    @Test fun `a creator with many videos is not repeated once the others are used up`() {
        val out = roundRobin(listOf(group(yt[0], 5), group(tt[0], 2)))
        assertTrue(noRepeat(out))
        assertEquals(5, out.size) // yt, tt, yt, tt, yt; the lone rest of yt would repeat the creator
    }

    @Test fun `the creator of the previous item does not start the next batch`() {
        val out = roundRobin(listOf(group(yt[0], 2), group(tt[0], 2)), previous = youtubeFeedItem(yt[0], "x").creatorKey)
        assertEquals("@t1", out.first().creatorHandle)
        assertTrue(noRepeat(out))
    }

    @Test fun `saved videos are left out, seen ones go to the end`() {
        val a = group(yt[0], 3)
        val b = group(tt[0], 3)
        val c = group(yt[1], 2)
        val out = mixFeed(listOf(a, b, c), saved = setOf(a[0].key), seen = setOf(b[0].videoId))
        assertFalse(out.any { it.key == a[0].key })
        assertEquals(b[0].videoId, out.last().videoId)
        assertEquals(7, out.size)
        assertTrue(noRepeat(out))
    }

    @Test fun `videos that are already in the feed are not added again`() {
        val a = group(yt[0], 3)
        val skip = setOf(a[0].key, a[1].key)
        val out = mixFeed(listOf(a, group(tt[0], 2)), emptySet(), emptySet(), skip = skip)
        assertFalse(out.any { it.key in skip })
    }

    @Test fun `curated list holds 17 youtube and 17 tiktok creators, no Instagram, no Fitnesskoch Tim on YouTube`() {
        val all = parseCreators(File("src/main/assets/creators.json").readText())
        assertEquals(17, all.count { it.platform == Platform.YOUTUBE })
        assertEquals(17, all.count { it.platform == Platform.TIKTOK })
        assertEquals(34, all.size)
        assertFalse(all.any { it.platform == Platform.YOUTUBE && it.name == "Fitnesskoch Tim" })
        assertTrue(all.filter { it.platform == Platform.YOUTUBE }.all { it.playlist == "UUSH" + it.id.drop(2) })
        assertEquals(all.size, all.map { it.key }.toSet().size)
    }
}
