package app.snackable.feed

import app.snackable.extract.parseTiktokEmbed
import app.snackable.extract.parseTiktokEmbedIds
import app.snackable.fixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Sprint 8b C4: the TikTok `coverUrl` is read next to the id and nothing else. */
class PosterTest {
    private fun page(state: String) = """<script id="__FRONTITY_CONNECT_STATE__" type="application/json">$state</script>"""

    @Test fun `real embed gives the cover where there is one, the ids stay as before`() {
        val v = parseTiktokEmbed(fixture("tiktok_embed_chefkoch.html"))!!
        assertEquals(13, v.size)
        assertEquals("https://p19-common-sign.tiktokcdn-us.com/tos-no1a-p-0037-no/cover-b", v.first().coverUrl)
        assertEquals(2, v.count { it.coverUrl != null })
        assertEquals(v.map { it.id }, parseTiktokEmbedIds(fixture("tiktok_embed_chefkoch.html")))
    }

    @Test fun `only https covers are taken`() {
        val v = parseTiktokEmbed(page("""{"source":{"data":{"/embed/@x":{"videoList":[
            {"id":"7700000000000000002","coverUrl":"http://x.example/a.jpg"},{"id":"7700000000000000001","coverUrl":"https://x.example/b.jpg","desc":"Zutaten"}]}}}}"""))!!
        assertEquals(listOf("7700000000000000002", "7700000000000000001"), v.map { it.id })
        assertNull(v[0].coverUrl)
        assertEquals("https://x.example/b.jpg", v[1].coverUrl)
    }
}
