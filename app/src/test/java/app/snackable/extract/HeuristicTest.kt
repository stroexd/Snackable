package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.fixture
import app.snackable.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

class HeuristicTest {
    @Test fun germanCaptionWithEmojisAndHashtags() {
        val r = parseRecipe(source(fixture("de_caption_emojis.txt")))
        assertEquals("One-Pot-Pasta für 2 Personen", r.title)
        assertEquals(2, r.servings)
        assertEquals(
            listOf(
                Ingredient(250.0, "g", "Spaghetti"), Ingredient(1.0, "Dose", "Tomaten"), Ingredient(2.0, "EL", "Olivenöl"),
                Ingredient(0.5, "TL", "Salz"), Ingredient(null, "", "Basilikum"),
            ),
            r.ingredients,
        )
        assertEquals(listOf("Alles in einen Topf geben", "10 Min köcheln lassen"), r.steps)
        assertEquals(listOf("lecker", "pasta", "onepot", "rezept"), r.tags)
    }

    @Test fun englishCaptionWithFractions() {
        val r = parseRecipe(source(fixture("en_caption.txt")))
        assertEquals(4, r.servings)
        assertEquals(
            listOf(
                Ingredient(1.5, "cups", "flour"), Ingredient(2.0, "tbsp", "butter"), Ingredient(1.0, "", "egg"),
                Ingredient(1.5, "cups", "milk"), Ingredient(0.5, "tsp", "salt"),
            ),
            r.ingredients,
        )
        assertEquals(listOf("Mix everything until smooth.", "Fry in a hot pan for 2 minutes per side."), r.steps)
    }

    @Test fun youtubeDescriptionOnlyUsesBlocks() {
        val r = parseRecipe(source(fixture("yt_description_ingredients.txt"), title = "Ofengemüse #shorts", platform = app.snackable.data.Platform.YOUTUBE))
        assertEquals("Ofengemüse", r.title)
        assertEquals(listOf("Zucchini", "rote Paprika", "Olivenöl", "Salz"), r.ingredients.map { it.name })
        assertEquals(listOf("Gemüse würfeln und mit Öl mischen.", "Bei 200 Grad 25 Minuten backen."), r.steps)
    }

    @Test fun noRecipe() {
        val r = parseRecipe(source(fixture("no_recipe.txt")))
        assertTrue(r.ingredients.isEmpty() && r.steps.isEmpty())
        assertEquals(listOf("vlog", "summer"), r.tags)
        assertEquals("Bester Tag am Meer", r.title)
        assertEquals(fixture("no_recipe.txt").trim(), r.rawText.trim())
    }

    @Test fun ingredientLines() = mapOf(
        "200g Mehl" to Ingredient(200.0, "g", "Mehl"),
        "1,5 l Milch" to Ingredient(1.5, "l", "Milch"),
        "1/2 cup sugar" to Ingredient(0.5, "cup", "sugar"),
        "½ TL Salz" to Ingredient(0.5, "TL", "Salz"),
        "1 ½ cups sugar" to Ingredient(1.5, "cups", "sugar"),
        "2 cups of rice" to Ingredient(2.0, "cups", "rice"),
        "Salz und Pfeffer" to Ingredient(null, "", "Salz und Pfeffer"),
        "3 Eier" to Ingredient(3.0, "", "Eier"),
    ).forEach { (line, want) -> assertEquals(line, want, parseIngredientLine(line)) }

    @Test fun rangeKeepsLowerBoundAndFullRangeInName() {
        val i = parseIngredientLine("2-3 Zehen Knoblauch")
        assertEquals(2.0, i.amount)
        assertEquals("Zehen", i.unit)
        assertTrue(i.name, i.name.startsWith("Knoblauch") && "2-3" in i.name)
    }

    @Test fun titleCleanup() {
        assertEquals("Feta-Pasta", cleanTitle("🍅✨ Feta-Pasta #pasta #viral"))
        assertEquals("Rezept", cleanTitle("#nur #tags"))
    }

    private fun parse(name: String) = parseRecipe(source(fixture(name)))
    private fun ing(a: Double?, unit: String, name: String) = Ingredient(a, unit, name)

    @Test fun germanSubsectionsSchrittStepsAndTime() {
        val r = parse("de_subsections.txt")
        assertEquals("Die BESTEN Zimtschnecken 🤤 (für 12 Stück)", r.title)
        assertEquals(45, r.totalMinutes)
        assertEquals(
            listOf(
                ing(500.0, "g", "Mehl"), ing(1.0, "Pck", "Trockenhefe"), ing(250.0, "ml", "Milch"), ing(1.0, "Prise", "Salz"),
                ing(100.0, "g", "weiche Butter"), ing(1.5, "TL", "Zucker"),
            ),
            r.ingredients.filterNot { it.name.startsWith("Zimt") },
        )
        assertEquals(2.0, r.ingredients.single { it.name.startsWith("Zimt") }.amount) // en-dash range
        assertEquals(listOf("Teig kneten und 1 Std. gehen lassen.", "Ausrollen, füllen, aufrollen.", "Bei 180 °C 20 Min backen."), r.steps)
        assertEquals(listOf("zimtschnecken", "backen", "fika"), r.tags)
    }

    @Test fun englishUppercaseEmojiHeadersAndFooter() {
        val r = parse("en_uppercase_emoji_headers.txt")
        assertEquals(15, r.totalMinutes)
        assertEquals(
            listOf(ing(1.0, "lb", "shrimp"), ing(3.0, "tbsp", "butter"), ing(4.0, "cloves", "garlic"), ing(0.25, "cup", "parsley"),
                ing(1.0, "can", "(400 ml) coconut milk")),
            r.ingredients,
        )
        assertEquals(listOf("Melt the butter.", "Add garlic and shrimp, cook 3 min.", "Stir in coconut milk."), r.steps)
    }

    @Test fun inlineIngredientListAndInlineStep() {
        val r = parse("de_inline_list.txt")
        assertEquals(4, r.servings)
        assertEquals(listOf(ing(3.0, "", "Bananen"), ing(2.0, "", "Eier"), ing(150.0, "g", "Haferflocken")), r.ingredients)
        assertEquals(listOf("Alles pürieren und 30 Min bei 180 Grad backen."), r.steps)
    }

    @Test fun keycapWithoutVariationSelectorAndCirca() {
        val r = parse("de_keycap_no_vs16.txt")
        assertEquals(listOf("Kartoffeln halbieren", "Mit Öl mischen", "40 Min backen"), r.steps)
        assertEquals(ing(1.0, "kg", "Kartoffeln"), r.ingredients[0])
        assertEquals(ing(null, "", "Salz & Pfeffer"), r.ingredients[2])
    }

    @Ignore("heuristic: 'ca. 3 EL Öl' – leading 'ca.' prevents amount parsing (amount null, unit empty)")
    @Test fun circaPrefix() = assertEquals(ing(3.0, "EL", "Öl"), parseIngredientLine("ca. 3 EL Öl"))

    @Ignore("heuristic: amount after name ('Rote Linsen 200 g') is not recognised; whole line becomes the name")
    @Test fun amountAfterName() = assertEquals(
        listOf(ing(200.0, "g", "Rote Linsen"), ing(400.0, "ml", "Kokosmilch"), ing(1.0, "", "Zwiebel"), ing(2.0, "TL", "Currypulver")),
        parse("de_amount_after_name.txt").ingredients,
    )

    @Ignore("heuristic: numbered lines under 'Zutaten:' are treated as steps, so ingredients land in steps")
    @Test fun numberedIngredients() {
        val r = parse("de_numbered_ingredients.txt")
        assertEquals(listOf(ing(800.0, "g", "Tomaten"), ing(1.0, "", "Zwiebel"), ing(2.0, "EL", "Olivenöl")), r.ingredients)
        assertEquals(listOf("Zwiebel anschwitzen.", "Tomaten dazu, 20 Min köcheln."), r.steps)
    }

    @Ignore("heuristic: prose captions without sections/amounts yield no ingredients or steps (needs Claude before; now 'Kein Rezept' state)")
    @Test fun proseCaption() {
        val r = parse("de_prose.txt")
        assertTrue(r.ingredients.isNotEmpty() && r.steps.isNotEmpty())
    }

    @Test fun units() = mapOf(
        "500ml Milch" to ing(500.0, "ml", "Milch"),
        "1 Pck. Vanillezucker" to ing(1.0, "Pck", "Vanillezucker"),
        "1 Bund Petersilie" to ing(1.0, "Bund", "Petersilie"),
        "1 Msp. Muskat" to ing(1.0, "Msp", "Muskat"),
        "8 oz cream cheese" to ing(8.0, "oz", "cream cheese"),
        "2 Zehen Knoblauch" to ing(2.0, "Zehen", "Knoblauch"),
        "3 Knoblauchzehen" to ing(3.0, "", "Knoblauchzehen"),
        "1 Ei (Größe M)" to ing(1.0, "", "Ei (Größe M)"),
        "250 g Gnocchi" to ing(250.0, "g", "Gnocchi"),
        "1 Glas Kichererbsen" to ing(1.0, "Glas", "Kichererbsen"),
    ).forEach { (line, want) -> assertEquals(line, want, parseIngredientLine(line)) }


    @Test fun servingsInHeaderAndUppercaseStepWithDash() {
        val r = parse("de_trailing_emoji.txt")
        assertEquals(2, r.servings)
        assertEquals(listOf("Alles in eine Form.", "25 Min backen."), r.steps)
        assertEquals(ing(3.0, "EL", "Olivenöl"), r.ingredients[2]) // inline hashtag dropped
    }

    @Ignore("heuristic: trailing emoji stays in the ingredient name ('Feta 🧀')")
    @Test fun trailingEmojiInName() = assertEquals(
        listOf("Feta", "Kirschtomaten", "Olivenöl"),
        parse("de_trailing_emoji.txt").ingredients.map { it.name },
    )
}
