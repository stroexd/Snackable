package app.snackable.extract

import app.snackable.data.Platform
import app.snackable.fixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class FetchParseTest {
    @Test fun youtubePage() {
        val p = parseYoutubePage(fixture("youtube_watch.html"), "https://youtu.be/abc123XYZ_-")
        assertEquals(Platform.YOUTUBE, p.source.platform)
        assertEquals("Ofengemüse in 30 Min {schnell}", p.source.title)
        assertEquals("Zutaten:\n- 2 Zucchini\n- 3 EL Öl \"extra vergine\" }\nZubereitung:\n1. Backen", p.source.description)
        assertEquals("https://i.ytimg.com/vi/abc123XYZ_-/hq720.jpg", p.source.thumbnailUrl)
        assertEquals("Koch mit Max", p.source.author)
        // German track is preferred over the first (English) one.
        assertEquals("https://www.youtube.com/api/timedtext?v=abc123XYZ_-&lang=de&fmt=json3", p.captionUrl)
    }

    @Test fun youtubePageWithoutPlayerResponseFails() {
        assert(runCatching { parseYoutubePage("<html>consent</html>", "u") }.isFailure)
    }

    @Test fun jsonObjectCut() {
        assertEquals("""{"a":"}{\"","b":{}}""", extractJsonObject("""x = {"a":"}{\"","b":{}};y""", Regex("""x = \{""")))
        assertNull(extractJsonObject("x = {\"a\":1", Regex("""x = \{""")))
        assertNull(extractJsonObject("nothing", Regex("""x = \{""")))
    }

    @Test fun captions() {
        assertEquals("Heute machen wir Ofengemüse.", parseCaptionsJson3(fixture("youtube_captions.json3")))
        assertNull(parseCaptionsJson3("""{"events":[]}"""))
    }

    @Test fun tiktokPage() {
        val s = parseTiktokPage(fixture("tiktok_page.html"), "https://vm.tiktok.com/ZMabc/")
        assertEquals("https://p16-sign.tiktokcdn.com/thumb.jpeg", s.thumbnailUrl)
        assertEquals("Koch", s.author)
        // The web caption comes without line breaks: the inline list still has to come apart.
        val r = parseRecipe(s)
        assertEquals("Feta-Pasta 🍅 für 4 Personen", r.title)
        assertEquals(listOf(400.0, 200.0, 1.0), r.ingredients.map { it.amount })
        assertEquals(listOf("Feta in die Form", "20 Min. backen"), r.steps)
    }

    @Test fun tiktokRemovedVideo() {
        assertThrows(java.io.IOException::class.java) {
            parseTiktokPage("""<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">{"__DEFAULT_SCOPE__":{}}</script>""", "u")
        }
    }

    @Test fun instagramReel() {
        val s = parseInstagramMeta(fixture("instagram_reel.html"), "https://www.instagram.com/reel/C1abc/")
        assertEquals(
            "Cremige Pasta 🍝 mit Pilzen & Sahne\nZutaten:\n- 200 g Pasta\n- 100 ml Sahne\nKoch's Tipp: viel Pfeffer #pasta",
            s.description,
        )
        assertEquals("Cremige Pasta 🍝 mit Pilzen & Sahne", s.title)
        assertEquals("https://scontent.cdninstagram.com/v/t51/reel.jpg?stp=dst&_nc_ht=x", s.thumbnailUrl)
    }

    @Test(expected = NeedsManualText::class)
    fun instagramLoginWall() { parseInstagramMeta(fixture("instagram_login.html"), "u") }

    @Test fun metaTagsAnyAttributeOrder() {
        val m = metaTags("""<meta content='b' name="x"><META PROPERTY="og:y" CONTENT="&lt;c&gt;"/><meta charset="utf-8">""")
        assertEquals(mapOf("x" to "b", "og:y" to "<c>"), m)
    }

    @Test fun instagramPrefix() {
        assertEquals("Pasta", stripInstagramPrefix("12 likes, 3 comments - koch on May 1, 2026: \"Pasta\""))
        assertEquals("Pasta", stripInstagramPrefix("1.234 „Gefällt mir“-Angaben, 5 Kommentare - koch am 1. Mai 2026: „Pasta“"))
        assertEquals("Nur Text", stripInstagramPrefix(" Nur Text "))
    }

    @Test fun entities() {
        assertEquals("\"&'ä🍝 ", decodeHtmlEntities("&quot;&amp;&#39;&auml;&#x1F35D;&#32;"))
        assertEquals("&quot; &bogus; &#xZZ;", decodeHtmlEntities("&amp;quot; &bogus; &#xZZ;"))
    }
}
