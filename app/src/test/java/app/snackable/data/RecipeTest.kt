package app.snackable.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
