package app.snackable.extract

import app.snackable.fixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Sprint 8 C1: the creator embed reader. The fixture is the real `tiktok.com/embed/@chefkoch` state (07.12.2026), cut to ids. */
class TiktokEmbedTest {
    private fun page(state: String) = """<html><body><script id="__FRONTITY_CONNECT_STATE__" type="application/json">$state</script></body></html>"""

    @Test fun `real page gives the 13 ids, newest first`() {
        val ids = parseTiktokEmbedIds(fixture("tiktok_embed_chefkoch.html"))!!
        assertEquals(13, ids.size)
        assertEquals("7716492519785172246", ids.first())
        assertEquals("7530940039841336598", ids.last())
        assertEquals(ids.sortedDescending(), ids)
    }

    @Test fun `only ids are taken, everything else is ignored`() {
        val ids = parseTiktokEmbedIds(page("""{"source":{"data":{"/embed/@x":{"videoList":[{"id":"7700000000000000001","desc":"Zutaten 200 g Mehl","playCount":5,"playAddr":"https://v.example/x"}]}}}}"""))
        assertEquals(listOf("7700000000000000001"), ids)
    }

    @Test fun `no state, captcha page, wrong shape or entries without id are a structure break`() {
        assertNull(parseTiktokEmbedIds("<html><body>Verify to continue (captcha)</body></html>"))
        assertNull(parseTiktokEmbedIds(page("not json")))
        assertNull(parseTiktokEmbedIds(page("""{"source":{"data":{}}}""")))
        assertNull(parseTiktokEmbedIds(page("""{"source":{"data":{"/embed/@x":{"items":[]}}}}""")))
        assertNull(parseTiktokEmbedIds(page("""{"source":{"data":{"/embed/@x":{"videoList":[{"vid":"1"},{"id":"abc"}]}}}}""")))
    }

    @Test fun `a creator without videos is an empty list, not a break`() {
        assertEquals(emptyList<String>(), parseTiktokEmbedIds(page("""{"source":{"data":{"/embed/@x":{"videoList":[]}}}}""")))
    }

    @Test fun `duplicates are dropped`() {
        val ids = parseTiktokEmbedIds(page("""{"source":{"data":{"/embed/@x":{"videoList":[{"id":"7700000000000000001"},{"id":"7700000000000000001"}]}}}}"""))
        assertEquals(listOf("7700000000000000001"), ids)
    }
}
