package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.fixture
import app.snackable.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
            r.ings,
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
            r.ings,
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
        // A whole flattened caption as "title": keep the first phrase.
        assertEquals("Pasta Aglio e Olio", cleanTitle("Pasta Aglio e Olio 🍝 Schnell, günstig, lecker! Rezept: Zutaten Spaghetti Knoblauch Olivenöl"))
        assertEquals("Ofen-Feta mit Tomaten", cleanTitle("Ofen-Feta mit Tomaten. Heute zeige ich euch mein liebstes Rezept für den Feierabend"))
        assertEquals("Das perfekte vegane Weihnachtsessen!", cleanTitle("Das perfekte vegane Weihnachtsessen!"))
    }

    @Test fun flattenedWebCaption() {
        // TikTok on the web: line breaks become one or two spaces.
        val caption = "Kartoffelpuffer 🥔 Zutaten: (Für 2 Portionen) ▫️1,5 kg Kartoffeln ▫️2 Eier ▫️Salz Zubereitung: Kartoffeln reiben und ausbacken. #puffer"
        val r = parseRecipe(source(caption))
        assertEquals("Kartoffelpuffer", r.title)
        assertEquals(listOf(ing(1.5, "kg", "Kartoffeln"), ing(2.0, "", "Eier"), ing(null, "", "Salz")), r.ings)
        assertEquals(listOf("Kartoffeln reiben und ausbacken."), r.steps)
        assertEquals(2, r.servings)

        val gaps = parseRecipe(source("Hackpfanne mit Ei und viel Gemüse für zwei hungrige Leute Zutaten: 3 Peperoni  1 große Zwiebel  2 Zehen Knoblauch  3 Eier"))
        assertEquals(listOf(3.0, 1.0, 2.0, 3.0), gaps.ingredients.map { it.amount })

        val bareHeader = parseRecipe(source("Blätterteig-Snack Zutaten: * 1 Rolle Blätterteig * 125 g Creme fraîche Anleitungen * Ofen vorheizen * 20 Minuten backen"))
        assertEquals(2, bareHeader.ingredients.size)
        assertEquals(listOf("Ofen vorheizen", "20 Minuten backen"), bareHeader.steps)
    }

    @Test fun proseStepsAfterListWithoutHeader() {
        val r = parseRecipe(source("Nudeln\nZutaten:\n- 100 g Nudeln\n- 2 TL Chili\n\nZuerst kochen wir die Nudeln und erhitzen das Öl.\nDann alles mischen und servieren."))
        assertEquals(2, r.ingredients.size)
        assertEquals(listOf("Zuerst kochen wir die Nudeln und erhitzen das Öl.", "Dann alles mischen und servieren."), r.steps)
    }

    @Test fun decimalCommaInInlineList() =
        assertEquals(listOf(1.5, 2.0), parseRecipe(source("Brot\nZutaten: 1,5 kg Mehl, 2 Eier")).ingredients.map { it.amount })

    private fun parse(name: String) = parseRecipe(source(fixture(name)))
    /** Ingredients without their source line, to compare the parsed values. */
    private val app.snackable.data.Recipe.ings get() = ingredients.map { it.copy(sourceLine = "") }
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
            r.ings.filterNot { it.name.startsWith("Zimt") },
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
            r.ings,
        )
        assertEquals(listOf("Melt the butter.", "Add garlic and shrimp, cook 3 min.", "Stir in coconut milk."), r.steps)
    }

    @Test fun inlineIngredientListAndInlineStep() {
        val r = parse("de_inline_list.txt")
        assertEquals(4, r.servings)
        assertEquals(listOf(ing(3.0, "", "Bananen"), ing(2.0, "", "Eier"), ing(150.0, "g", "Haferflocken")), r.ings)
        assertEquals(listOf("Alles pürieren und 30 Min bei 180 Grad backen."), r.steps)
    }

    @Test fun keycapWithoutVariationSelectorAndCirca() {
        val r = parse("de_keycap_no_vs16.txt")
        assertEquals(listOf("Kartoffeln halbieren", "Mit Öl mischen", "40 Min backen"), r.steps)
        assertEquals(ing(1.0, "kg", "Kartoffeln"), r.ings[0])
        assertEquals(ing(null, "", "Salz & Pfeffer"), r.ings[2])
    }

    @Test fun circaPrefix() = assertEquals(ing(3.0, "EL", "Öl"), parseIngredientLine("ca. 3 EL Öl"))

    @Test fun amountAfterName() = assertEquals(
        listOf(ing(200.0, "g", "Rote Linsen"), ing(400.0, "ml", "Kokosmilch"), ing(1.0, "", "Zwiebel"), ing(2.0, "TL", "Currypulver")),
        parse("de_amount_after_name.txt").ings,
    )

    @Test fun numberedIngredients() {
        val r = parse("de_numbered_ingredients.txt")
        assertEquals(listOf(ing(800.0, "g", "Tomaten"), ing(1.0, "", "Zwiebel"), ing(2.0, "EL", "Olivenöl")), r.ings)
        assertEquals(listOf("Zwiebel anschwitzen.", "Tomaten dazu, 20 Min köcheln."), r.steps)
    }

    @Test fun proseCaption() {
        val r = parse("de_prose.txt")
        assertEquals(listOf(ing(null, "", "Bananen"), ing(2.0, "", "Eier"), ing(null, "", "etwas Haferflocken")), r.ings)
        assertEquals(listOf("Alles mischen, in die Pfanne und von beiden Seiten goldbraun braten."), r.steps)
        // Nothing invented: every ingredient points at the sentence it was read from.
        assertTrue(r.ingredients.all { it.sourceLine.startsWith("Schnelles Frühstück") && it.sourceLine in fixture("de_prose.txt") })
    }

    @Test fun proseAmountMentions() {
        val r = parse("de_prose_mentions.txt")
        assertEquals(
            listOf(ing(500.0, "g", "Mehl"), ing(1.0, "Pck", "Trockenhefe"), ing(350.0, "ml", "lauwarmem Wasser"), ing(1.0, "TL", "Salz")),
            r.ings, // "1 Std.", "220 Grad", "40 Min" are not ingredients
        )
        assertEquals(2, r.steps.size)
        assertTrue(r.steps[1], r.steps[1].startsWith("1 Std. gehen lassen"))
    }

    @Test fun chattyCaptionWithVerbIsNoRecipe() {
        val r = parseRecipe(source("Heute koche ich mal wieder für euch! Wer hat Lust? #vlog"))
        assertTrue(r.ingredients.isEmpty() && r.steps.isEmpty())
    }

    @Test fun numberedStepsRightAfterBulletIngredients() {
        val r = parse("de_bullets_then_numbers.txt")
        assertEquals(listOf("Mehl", "Eier", "Milch"), r.ingredients.map { it.name })
        assertEquals(listOf("Alles glatt verrühren.", "In heißer Pfanne ausbacken."), r.steps)
    }

    @Test fun sourceLineIsTheExactOriginalLine() {
        val r = parse("de_trailing_emoji.txt")
        assertEquals(listOf("- 200g Feta 🧀", "- 250 g Kirschtomaten 🍅", "- 3 EL Olivenöl #olivenöl"), r.ingredients.map { it.sourceLine })
        assertEquals("", parseIngredientLine("200 g Mehl").sourceLine) // hand-typed lines have none
    }

    @Test fun lineVariants() = mapOf(
        "zwei Eier" to ing(2.0, "", "Eier"),
        "Mehl Type 405" to ing(null, "", "Mehl Type 405"),
        "Mehl: 500 g" to ing(500.0, "g", "Mehl"),
        "Knoblauch 2 Zehen" to ing(2.0, "Zehen", "Knoblauch"),
        "ca. 200 ml Sahne" to ing(200.0, "ml", "Sahne"),
    ).forEach { (line, want) -> assertEquals(line, want, parseIngredientLine(line)) }

    @Test fun trailingNumberOutsideSectionIsNotAnIngredient() {
        val r = parseRecipe(source("Meal Prep Folge 3\nHeute: Pasta"))
        assertTrue(r.ingredients.toString(), r.ingredients.isEmpty())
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
        assertEquals(ing(3.0, "EL", "Olivenöl"), r.ings[2]) // inline hashtag dropped
    }

    @Test fun trailingEmojiInName() = assertEquals(
        listOf("Feta", "Kirschtomaten", "Olivenöl"),
        parse("de_trailing_emoji.txt").ingredients.map { it.name },
    )
}
