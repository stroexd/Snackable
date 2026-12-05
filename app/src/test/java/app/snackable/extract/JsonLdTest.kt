package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.fixture
import app.snackable.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsonLdTest {
    private val caption = source("Ofen-Feta 🍅 Rezept auf meinem Blog: https://kochblog.example/ofen-feta #feta")

    @Test fun graphWithSectionsYieldArrayAndImageObject() {
        val r = parseJsonLdRecipe(fixture("website_recipe.html"), caption, "https://kochblog.example/ofen-feta")!!
        assertEquals("Ofen-Feta mit Tomaten & Pasta", r.title)
        assertEquals(4, r.servings)
        assertEquals(65, r.totalMinutes)
        assertEquals("https://kochblog.example/feta-1200.jpg", r.thumbnailUrl)
        assertEquals(Ingredient(400.0, "g", "Pasta", "400 g Pasta"), r.ingredients[0])
        assertEquals(Ingredient(2.0, "Zehen", "Knoblauch", "2 Zehen Knoblauch"), r.ingredients[3])
        assertEquals(Ingredient(null, "", "Salz & Pfeffer", "Salz & Pfeffer"), r.ingredients[5])
        assertEquals(listOf("Tomaten und Feta in eine Form geben.", "30 Min bei 200 °C backen.", "Mit der Pasta mischen."), r.steps)
        // The social post stays the source; the website is remembered next to it.
        assertEquals(caption.url, r.sourceUrl)
        assertEquals("https://kochblog.example/ofen-feta", r.websiteUrl)
        assertEquals(listOf("feta"), r.tags)
        assertEquals(caption.rawText, r.rawText)
    }

    @Test fun topLevelArrayStringInstructionsAndPrepPlusCook() {
        val r = parseJsonLdRecipe(fixture("website_recipe_plain.html"), caption, "https://blog.example/dal")!!
        assertEquals("Rote Linsen Dal", r.title)
        assertEquals(2, r.servings)
        assertEquals(35, r.totalMinutes)
        assertEquals("https://blog.example/dal-16x9.jpg", r.thumbnailUrl)
        assertEquals(listOf("rote Linsen", "Kokosmilch", "Zwiebel"), r.ingredients.map { it.name })
        assertEquals(listOf("Zwiebel anschwitzen.", "Linsen und Kokosmilch dazu,", "25 Min köcheln."), r.steps)
    }

    @Test fun noRecipeOrBrokenJson() {
        assertNull(parseJsonLdRecipe(fixture("website_no_recipe.html"), caption, "u"))
        assertNull(parseJsonLdRecipe("<html>no scripts</html>", caption, "u"))
    }

    @Test fun durations() = mapOf("PT1H30M" to 90, "PT45M" to 45, "P0DT2H0M" to 120, "PT0S" to null, "" to null, "soon" to null)
        .forEach { (iso, want) -> assertEquals(iso, want, minutes(iso)) }

    @Test fun linksSkipSocialAndPreferRecipeLines() {
        val text = """
            Mein Equipment: https://amzn.to/abc und https://shop.example/pfanne
            Folgt mir auf https://www.instagram.com/koch/ und https://linktr.ee/koch
            Das ganze Rezept: https://www.kochblog.example/feta.
            Video: https://youtu.be/abc123XYZ_-
        """.trimIndent()
        assertEquals(listOf("https://www.kochblog.example/feta", "https://shop.example/pfanne"), recipeLinks(text))
        assertEquals(emptyList<String>(), recipeLinks("keine Links #pasta"))
    }
}
