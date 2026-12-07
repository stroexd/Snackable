package app.snackable.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RecipeTest {
    private val recipe = Recipe(
        id = 7, title = "Käsespätzle „Omas Art“", servings = 2, totalMinutes = null,
        ingredients = listOf(Ingredient(200.0, "g", "Mehl", "• 200g Mehl 🌾"), Ingredient(null, "", "Salz"), Ingredient(1.5, "EL", "Öl")),
        steps = listOf("Teig rühren.", "Schaben – fertig."), tags = listOf("käse"),
        sourceUrl = "https://youtu.be/abc123XYZ_-", platform = Platform.YOUTUBE, thumbnailUrl = null,
        rawText = "Roh\ntext 🍝", favorite = true, createdAt = 1234, websiteUrl = "https://blog.example/spaetzle",
    )

    @Test fun amounts() = mapOf(2.0 to "2", 0.5 to "½", 1.5 to "1 ½", 0.25 to "¼", 0.75 to "¾", 1.0 / 3 to "⅓", 0.4 to "0,4", 2.125 to "2,13")
        .forEach { (a, want) -> assertEquals(want, formatAmount(a)) }

    @Test fun scaling() {
        assertEquals(Ingredient(400.0, "g", "Mehl"), Ingredient(200.0, "g", "Mehl").scaled(4.0 / 2))
        assertEquals(Ingredient(null, "", "Salz"), Ingredient(null, "", "Salz").scaled(2.0))
        assertEquals("3 EL", Ingredient(1.5, "EL", "Öl").scaled(2.0).display())
        assertEquals("", Ingredient(null, "", "Salz").display())
    }

    @Test fun jsonRoundTrip() = assertEquals(recipe, recipeFromJson(recipe.toJson()))

    @Test fun oldJsonWithoutNewFieldsStillLoads() {
        val old = recipe.toJson().apply { remove("websiteUrl") }
        old.getJSONArray("ingredients").getJSONObject(0).remove("sourceLine")
        val r = recipeFromJson(old)
        assertEquals(null, r.websiteUrl)
        assertEquals("", r.ingredients[0].sourceLine)
        assertEquals(recipe.copy(websiteUrl = null, ingredients = listOf(recipe.ingredients[0].copy(sourceLine = "")) + recipe.ingredients.drop(1)), r)
    }

    @Test fun quickSaveFieldsRoundTripAndOldFilesLoad() {
        val pending = recipe.copy(videoKey = "youtube:abc123XYZ_-", pending = true, loadAttempts = 1, ingredients = emptyList(), steps = emptyList())
        assertEquals(pending, recipeFromJson(pending.toJson()))
        val old = recipe.toJson().apply { remove("videoKey"); remove("pending"); remove("loadAttempts") } // file from before Sprint 7
        val r = recipeFromJson(old)
        assertNull(r.videoKey)
        assertFalse(r.pending)
        assertEquals(0, r.loadAttempts)
        assertEquals(recipe, r)
    }

    @Test fun withoutRecipeIsDerived() {
        val bare = recipe.copy(ingredients = emptyList(), steps = emptyList())
        assertTrue(bare.withoutRecipe)
        assertFalse(bare.copy(pending = true).withoutRecipe) // still loading is not "Ohne Rezept"
        assertFalse(bare.copy(steps = listOf("Kochen.")).withoutRecipe)
        assertFalse(bare.copy(ingredients = recipe.ingredients).withoutRecipe)
    }

    @Test fun saveLoadIsAtomic() {
        val dir = Files.createTempDirectory("store").toFile()
        val file = File(dir, "recipes.json")
        assertEquals(emptyList<Recipe>(), loadRecipes(file))
        saveRecipes(file, listOf(recipe, recipe.copy(id = 8, servings = null)))
        saveRecipes(file, listOf(recipe))
        assertEquals(listOf(recipe), loadRecipes(file))
        assertEquals(listOf("recipes.json"), dir.list()!!.toList()) // no leftover temp file
        assertFalse(File(dir, "recipes.json.tmp").exists())
    }

    private val empty = recipe.copy(servings = null, ingredients = emptyList(), steps = emptyList(), websiteUrl = null)
    private val parsed = Recipe(
        title = "Anderer Titel", servings = 4, totalMinutes = 20,
        ingredients = listOf(Ingredient(250.0, "g", "Nudeln", "250 g Nudeln")), steps = listOf("Kochen."), tags = listOf("neu"),
        sourceUrl = "https://example.org/x", platform = Platform.TIKTOK, thumbnailUrl = "https://cdn/x.jpg", rawText = "x",
        websiteUrl = "https://blog.example/nudeln",
    )

    @Test fun fillFromFillsOnlyWhatIsMissing() {
        val filled = fillFrom(empty, parsed, "250 g Nudeln\nKochen.")
        assertEquals(
            empty.copy(
                ingredients = parsed.ingredients, steps = parsed.steps, servings = 4, totalMinutes = 20,
                websiteUrl = "https://blog.example/nudeln", rawText = "Roh\ntext 🍝\n\n250 g Nudeln\nKochen.",
            ),
            filled,
        )
    }

    @Test fun fillFromNeverReplacesWhatIsThere() {
        val onlyStepsMissing = recipe.copy(steps = emptyList())
        val filled = fillFrom(onlyStepsMissing, parsed, "Text")
        // Time was empty, so it is filled; servings, ingredients and the recipe page were there and stay.
        assertEquals(onlyStepsMissing.copy(steps = parsed.steps, totalMinutes = 20, rawText = "Roh\ntext 🍝\n\nText"), filled)
        assertEquals(recipe.copy(totalMinutes = 20, rawText = "Roh\ntext 🍝\n\nText"), fillFrom(recipe, parsed, "Text"))
    }

    @Test fun fillFromWithoutOriginalTextTakesOnlyThePastedText() =
        assertEquals("Neu", fillFrom(empty.copy(rawText = ""), parsed, "Neu").rawText)

    // ---------- fillFrom (Sprint 6, T1): every counter-check fails for an implementation that replaces instead of fills ----------

    private val mine = listOf(Ingredient(200.0, "g", "Mehl", "• 200g Mehl 🌾"), Ingredient(null, "", "Salz"))
    private val mySteps = listOf("Teig rühren.", "Schaben – fertig.")
    private val textIngredients = listOf(Ingredient(500.0, "g", "Kartoffeln", "500 g Kartoffeln"), Ingredient(1.0, "", "Zwiebel", "1 Zwiebel"))
    private val textSteps = listOf("Kartoffeln kochen.", "Zwiebel braten.", "Mischen.")
    private val fromText = parsed.copy(ingredients = textIngredients, steps = textSteps)

    @Test fun fillFromBothEmptyTakesBoth() {
        val filled = fillFrom(empty, fromText, "neu")
        assertEquals(textIngredients, filled.ingredients) // with their original lines (amount stickers)
        assertEquals(textSteps, filled.steps)
    }

    @Test fun fillFromOnlyStepsMissingKeepsIngredientsExactly() {
        val existing = empty.copy(ingredients = mine)
        val filled = fillFrom(existing, fromText, "neu")
        assertEquals(textSteps, filled.steps)
        assertEquals(mine, filled.ingredients)
        assertTrue(filled.ingredients.none { it.name == "Kartoffeln" || it.name == "Zwiebel" }) // the text's ingredients are not taken
    }

    @Test fun fillFromOnlyIngredientsMissingKeepsStepsExactly() {
        val existing = empty.copy(steps = mySteps)
        val filled = fillFrom(existing, fromText, "neu")
        assertEquals(textIngredients, filled.ingredients)
        assertEquals(mySteps, filled.steps)
        assertTrue(filled.steps.none { it in textSteps })
    }

    @Test fun fillFromKeepsListsWhenTheTextHasNone() {
        // Text without steps (or ingredients): nothing to fill, and never "fill" with an empty list over existing data.
        assertEquals(emptyList<String>(), fillFrom(empty.copy(ingredients = mine), fromText.copy(steps = emptyList()), "x").steps)
        assertEquals(mine, fillFrom(empty.copy(ingredients = mine), fromText.copy(ingredients = emptyList()), "x").ingredients)
        assertEquals(mySteps, fillFrom(empty.copy(steps = mySteps), fromText.copy(steps = emptyList()), "x").steps)
    }

    @Test fun fillFromServingsTimeAndPageOnlyWhenEmpty() {
        val set = empty.copy(servings = 3, totalMinutes = 10, websiteUrl = "https://alt.example/r")
        // Existing values stay even when the text brings others …
        fillFrom(set, fromText, "x").let {
            assertEquals(3, it.servings); assertEquals(10, it.totalMinutes); assertEquals("https://alt.example/r", it.websiteUrl)
        }
        // … and are not cleared when the text brings none.
        fillFrom(set, fromText.copy(servings = null, totalMinutes = null, websiteUrl = null), "x").let {
            assertEquals(3, it.servings); assertEquals(10, it.totalMinutes); assertEquals("https://alt.example/r", it.websiteUrl)
        }
        // Empty ones are filled, each on its own.
        fillFrom(empty, fromText, "x").let {
            assertEquals(4, it.servings); assertEquals(20, it.totalMinutes); assertEquals("https://blog.example/nudeln", it.websiteUrl)
        }
        fillFrom(set.copy(totalMinutes = null), fromText, "x").let { assertEquals(3, it.servings); assertEquals(20, it.totalMinutes) }
        fillFrom(set.copy(servings = null), fromText, "x").let { assertEquals(4, it.servings); assertEquals(10, it.totalMinutes) }
        // Nothing on either side stays nothing.
        fillFrom(empty, fromText.copy(servings = null, totalMinutes = null, websiteUrl = null), "x").let {
            assertNull(it.servings); assertNull(it.totalMinutes); assertNull(it.websiteUrl)
        }
    }

    @Test fun fillFromAppendsPastedTextAfterABlankLine() {
        assertEquals("alt\n\nneu", fillFrom(empty.copy(rawText = "alt"), fromText, "neu").rawText)
        assertEquals("neu", fillFrom(empty.copy(rawText = ""), fromText, "neu").rawText) // no leading blank line
        // The pasted text goes in verbatim (multi-line, emojis), and the parsed recipe's own rawText is not used.
        val pasted = "Zutaten:\n500 g Kartoffeln 🥔\n\n1. Kochen."
        assertEquals("Roh\ntext 🍝\n\n$pasted", fillFrom(empty, fromText.copy(rawText = "anders"), pasted).rawText)
    }

    @Test fun fillFromKeepsIdentity() {
        val existing = empty.copy(thumbnailUrl = "https://cdn.example/foto.jpg", favorite = true)
        val other = fromText.copy(
            id = 99, title = "Anderer Titel", thumbnailUrl = "https://cdn/x.jpg", sourceUrl = "https://example.org/x",
            platform = Platform.TIKTOK, favorite = false, tags = listOf("neu"), createdAt = 5555,
        )
        val filled = fillFrom(existing, other, "neu")
        assertEquals(existing.id, filled.id)
        assertEquals(existing.title, filled.title)
        assertEquals(existing.thumbnailUrl, filled.thumbnailUrl)
        assertEquals(existing.sourceUrl, filled.sourceUrl)
        assertEquals(existing.platform, filled.platform)
        assertEquals(true, filled.favorite)
        assertEquals(listOf("käse"), filled.tags)
        assertEquals(1234L, filled.createdAt)
        // Favourite "off" is kept too (not or-ed with the text's).
        assertEquals(false, fillFrom(existing.copy(favorite = false), other.copy(favorite = true), "neu").favorite)
        // No photo stays no photo.
        assertNull(fillFrom(existing.copy(thumbnailUrl = null), other, "neu").thumbnailUrl)
    }
}
