package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Source
import app.snackable.data.formatAmount
import app.snackable.data.loadRecipes
import app.snackable.data.saveRecipes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** One smoke test per parser; the thorough suite lives elsewhere. */
class SmokeTest {
    private fun src(desc: String, title: String = "") = Source(Platform.TIKTOK, "https://vm.tiktok.com/ZMabc/", title, desc, null, null, null)

    @Test fun links() {
        assertEquals("https://vm.tiktok.com/ZMabc/", firstUrl("Schau mal 😍 https://vm.tiktok.com/ZMabc/ lecker!"))
        assertEquals("abc123XYZ_-", youtubeId("https://www.youtube.com/shorts/abc123XYZ_-?feature=share"))
        assertEquals(Platform.INSTAGRAM, detectPlatform("https://www.instagram.com/reel/C1abc/"))
        assertNull(detectPlatform("https://www.instagram.com/koch_profil/"))
    }

    @Test fun ingredientLine() {
        assertEquals(Ingredient(1.5, "cups", "sugar"), parseIngredientLine("1 ½ cups sugar"))
        assertEquals(Ingredient(1.5, "l", "Milch"), parseIngredientLine("1,5 l Milch"))
        assertEquals(Ingredient(null, "", "Salz und Pfeffer"), parseIngredientLine("Salz und Pfeffer"))
    }

    @Test fun recipe() {
        val r = parseRecipe(src(
            "🍝 One-Pot-Pasta für 2 Personen\nZutaten:\n▪️250 g Spaghetti\n▪️½ TL Salz\n▪️Basilikum\nZubereitung:\n1️⃣ Alles in einen Topf\n2️⃣ 10 Min köcheln\n#pasta #onepot",
        ))
        assertEquals(2, r.servings)
        assertEquals(listOf(Ingredient(250.0, "g", "Spaghetti"), Ingredient(0.5, "TL", "Salz"), Ingredient(null, "", "Basilikum")), r.ingredients)
        assertEquals(listOf("Alles in einen Topf", "10 Min köcheln"), r.steps)
        assertEquals(listOf("pasta", "onepot"), r.tags)
    }

    @Test fun youtubePage() {
        val html = """<script>var ytInitialPlayerResponse = {"videoDetails":{"title":"Pasta","shortDescription":"a } \" b","author":"k",""" +
            """"thumbnail":{"thumbnails":[{"url":"s"},{"url":"L"}]}},"captions":{"playerCaptionsTracklistRenderer":{"captionTracks":""" +
            """[{"baseUrl":"https://x/t?v=1","languageCode":"de"}]}}};</script>"""
        val p = parseYoutubePage(html, "u")
        assertEquals("a } \" b", p.source.description)
        assertEquals("L", p.source.thumbnailUrl)
        assertEquals("https://x/t?v=1&fmt=json3", p.captionUrl)
    }

    @Test fun captions() {
        assertEquals("Hallo Welt", parseCaptionsJson3("""{"events":[{"segs":[{"utf8":"Hallo"},{"utf8":" Welt"}]},{"tStartMs":1}]}"""))
    }

    @Test fun tiktok() {
        val s = parseTiktokOembed("""{"title":"Pasta\n200 g Mehl","thumbnail_url":"t","author_name":"a"}""", "u")
        assertEquals("Pasta", s.title)
        assertEquals("t", s.thumbnailUrl)
    }

    @Test fun instagram() {
        val html = """<meta property="og:image" content="img"><meta content="1,234 likes, 56 comments - koch on May 1, 2026: &quot;Cremige Pasta &#x1F35D; &amp; mehr&quot;" property="og:description">"""
        assertEquals("Cremige Pasta 🍝 & mehr", parseInstagramMeta(html, "u").description)
        assertTrue(runCatching { parseInstagramMeta("<html></html>", "u") }.exceptionOrNull() is NeedsManualText)
    }

    @Test fun entities() = assertEquals("\"&'ä", decodeHtmlEntities("&quot;&amp;&#39;&auml;"))

    @Test fun claude() {
        val req = org.json.JSONObject(buildRequestJson(src("200 g Mehl", "Brot")))
        assertEquals(CLAUDE_MODEL, req.getString("model"))
        assertTrue(!req.has("temperature") && !req.has("thinking"))
        val inner = """{"title":"Brot","servings":2,"totalMinutes":null,"ingredients":[{"amount":200,"unit":"g","name":"Mehl"}],"steps":["Backen"],"tags":[]}"""
        val body = org.json.JSONObject().put("stop_reason", "end_turn").put("content", org.json.JSONArray()
            .put(org.json.JSONObject().put("type", "thinking").put("thinking", ""))
            .put(org.json.JSONObject().put("type", "text").put("text", inner))).toString()
        assertEquals(Ingredient(200.0, "g", "Mehl"), parseResponse(body, src(""))!!.ingredients.single())
        assertNull(parseResponse("""{"stop_reason":"refusal","content":[]}""", src("")))
    }

    @Test fun amountsAndStore() {
        assertEquals("1 ½", formatAmount(1.5))
        assertEquals("0,4", formatAmount(0.4))
        val r = parseRecipe(src("Zutaten:\n200 g Mehl", "Brot"))
        val f = File.createTempFile("recipes", ".json")
        saveRecipes(f, listOf(r))
        assertEquals(listOf(r), loadRecipes(f))
    }
}
