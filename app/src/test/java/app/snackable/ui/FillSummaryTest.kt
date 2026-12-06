package app.snackable.ui

import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import org.junit.Assert.assertEquals
import org.junit.Test

class FillSummaryTest {
    private fun r(ingredients: Int, steps: Int) = Recipe(
        title = "T", servings = null, totalMinutes = null,
        ingredients = List(ingredients) { Ingredient(null, "", "Z$it") }, steps = List(steps) { "S$it" }, tags = emptyList(),
        sourceUrl = "https://vm.tiktok.com/ZMabc/", platform = Platform.TIKTOK, thumbnailUrl = null, rawText = "",
    )

    @Test fun snackbarSaysWhatWasAdded() {
        assertEquals("8 Zutaten und 6 Schritte ergänzt", fillSummary(r(0, 0), r(8, 6)))
        assertEquals("1 Zutat und 1 Schritt ergänzt", fillSummary(r(0, 0), r(1, 1)))
        assertEquals("6 Schritte ergänzt", fillSummary(r(4, 0), r(3, 6))) // ingredients were there: not counted
        assertEquals("8 Zutaten ergänzt", fillSummary(r(0, 2), r(8, 0)))
    }
}
