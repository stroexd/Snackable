package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.data.Recipe
import app.snackable.data.Source

// Offline recipe parser for structured captions (German + English). Claude handles the messy ones.

private val HASHTAG = Regex("""#([\p{L}\p{N}_]+)""")
private val URL_IN_LINE = Regex("""https?://|www\.""", RegexOption.IGNORE_CASE)
private val FOOTER = Regex(
    """\b(subscribe|abonnier\w*|follow|folg(e|t) mir|newsletter|affiliate|werbung|anzeige|instagram|facebook|pinterest|music|musik)\b""",
    RegexOption.IGNORE_CASE,
)
private const val ING_WORDS = """zutaten|ingredients?|du brauchst|was du brauchst|ihr braucht|einkaufsliste"""
private const val STEP_WORDS = """zubereitung|anleitung|so geht'?s|steps|instructions|method|directions|preparation"""
private val HEADER = Regex("""^($ING_WORDS|$STEP_WORDS)\b([^:]{0,30}?)(?::\s*(.*))?$""", RegexOption.IGNORE_CASE)
private val ING_HEADER = Regex("^($ING_WORDS)", RegexOption.IGNORE_CASE)

private val STEP_MARKERS = listOf(
    Regex("""^\d{1,2}️?⃣\s*"""),                                     // 1️⃣
    Regex("""^(?:schritt|step)\s*\d{1,2}\s*[:.)\-–]?\s*""", RegexOption.IGNORE_CASE), // Schritt 1:
    Regex("""^\d{1,2}\s*[.)]\s+"""),                                            // 1.  2)
)

private val SERVINGS = listOf(
    Regex("""f(?:ü|ue)r\s+(\d{1,2})\s*(?:personen|portionen|pers\b|leute)""", RegexOption.IGNORE_CASE),
    Regex("""(?:serves|servings|portionen|yield|makes)\s*:?\s*(\d{1,2})\b""", RegexOption.IGNORE_CASE),
    Regex("""\b(\d{1,2})\s*(?:portionen|personen|servings|portions)\b""", RegexOption.IGNORE_CASE),
)
private val TOTAL_TIME = Regex(
    """(?:gesamtzeit|zeit|dauer|total time|ready in|fertig in)\s*:?\s*(?:nur\s+)?(\d{1,3})\s*(?:min|minuten|minutes|mins)\b""",
    RegexOption.IGNORE_CASE,
)

private val VULGAR = mapOf('½' to 0.5, '¼' to 0.25, '¾' to 0.75, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '⅛' to 0.125)
private const val DEC = """\d+(?:[.,]\d+)?"""
private val AMOUNT = Regex("""^(?:(\d+)\s+(\d+)/(\d+)|(\d+)/(\d+)|($DEC)?\s*([½¼¾⅓⅔⅛])|($DEC))(\s*[-–]\s*$DEC)?""")
private val UNIT = Regex(
    """^(g|gr|gramm|kg|mg|ml|cl|dl|l|liter|el|tl|essl(?:ö|oe)ffel|teel(?:ö|oe)ffel|tbsp|tsp|tablespoons?|teaspoons?|cups?|oz|lbs?|""" +
        """prisen?|pinch|stück|stk|dosen?|cans?|packung(?:en)?|pck|päckchen|pkg|bund|zehen?|cloves?|scheiben?|slices?|""" +
        """handvoll|becher|tassen?|gläser|glas|msp|schuss|spritzer|zweige?|stangen?|blätter)\.?(?=[\s,;)]|$)""",
    RegexOption.IGNORE_CASE,
)

private fun num(s: String) = s.replace(',', '.').toDouble()

/** "1 ½ cups sugar" → (1.5, "cups", "sugar"); "Salz und Pfeffer" → (null, "", "Salz und Pfeffer"). */
fun parseIngredientLine(line: String): Ingredient {
    val text = line.trim()
    val m = AMOUNT.find(text) ?: return Ingredient(null, "", text)
    val g = m.groupValues
    val amount = when {
        g[1].isNotEmpty() -> g[1].toDouble() + g[2].toDouble() / g[3].toDouble()
        g[4].isNotEmpty() -> g[4].toDouble() / g[5].toDouble()
        g[7].isNotEmpty() -> (g[6].ifEmpty { null }?.let(::num) ?: 0.0) + VULGAR.getValue(g[7][0])
        else -> num(g[8])
    }
    var rest = text.substring(m.range.last + 1).trim()
    val unit = UNIT.find(rest)?.value?.trimEnd('.').orEmpty()
    rest = rest.drop(unit.length).trimStart('.', ' ').removePrefix("of ").trim()
    // A range ("2-3 Zehen") keeps the lower bound as amount and the full range in the name.
    val name = if (g[9].isNotEmpty()) "$rest (${m.value.replace(" ", "")})".trim() else rest
    return Ingredient(amount, unit, name.ifEmpty { unit })
}

private enum class Mode { NONE, INGREDIENTS, STEPS }

private fun isDecoration(cp: Int) = !Character.isLetterOrDigit(cp) && cp.toChar() !in "½¼¾⅓⅔⅛(\"„"

/** Leading bullets/emoji removed; returns (rest, hadDecoration). */
private fun stripDecoration(line: String): Pair<String, Boolean> {
    var i = 0
    while (i < line.length) {
        val cp = line.codePointAt(i)
        if (!isDecoration(cp)) break
        i += Character.charCount(cp)
    }
    return line.substring(i).trim() to (i > 0)
}

fun cleanTitle(title: String): String {
    val t = title.lineSequence().firstOrNull().orEmpty().replace(HASHTAG, "").replace(Regex("""\s+"""), " ")
    return stripDecoration(t).first.trimEnd { isDecoration(it.code) && it != ')' && it != '!' }.take(100).ifBlank { "Rezept" }
}

fun parseRecipe(source: Source): Recipe {
    val text = source.description
    val tags = HASHTAG.findAll(source.title + "\n" + text).map { it.groupValues[1] }.distinct().toList()
    val ingredients = mutableListOf<Ingredient>()
    val steps = mutableListOf<String>()
    var mode = Mode.NONE

    for (raw in text.lines()) {
        val noTags = raw.replace(HASHTAG, "").trim()
        if (noTags.isEmpty()) continue
        if (URL_IN_LINE.containsMatchIn(noTags) || FOOTER.containsMatchIn(noTags)) {
            mode = Mode.NONE
            continue
        }
        val (line, bulleted) = stripDecoration(noTags)
        if (line.isEmpty()) continue

        val marker = STEP_MARKERS.firstNotNullOfOrNull { it.find(line) }
        val header = HEADER.find(line)
        when {
            marker != null -> {
                line.substring(marker.range.last + 1).trim().takeIf { it.isNotEmpty() }?.let(steps::add)
                mode = Mode.STEPS
            }
            header != null -> {
                val isIng = ING_HEADER.containsMatchIn(header.groupValues[1])
                mode = if (isIng) Mode.INGREDIENTS else Mode.STEPS
                val inline = header.groupValues[3].trim()
                if (inline.isNotEmpty()) {
                    if (isIng) inline.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { ingredients += parseIngredientLine(it) }
                    else steps += inline
                }
            }
            line.endsWith(':') -> Unit // sub-heading like "Für die Soße:"
            mode == Mode.STEPS -> steps += line
            mode == Mode.INGREDIENTS -> if (line.length <= 80) ingredients += parseIngredientLine(line)
            else -> {
                // Outside any section only clear ingredient lines count, so intro prose is ignored.
                val ing = parseIngredientLine(line)
                val words = line.split(' ').size
                if (ing.amount != null && line.length <= 60 && (bulleted || ing.unit.isNotEmpty() || words <= 4)) ingredients += ing
            }
        }
    }

    val all = source.title + "\n" + text
    return Recipe(
        title = cleanTitle(source.title),
        servings = SERVINGS.firstNotNullOfOrNull { it.find(all) }?.groupValues?.get(1)?.toInt()?.takeIf { it > 0 },
        totalMinutes = TOTAL_TIME.find(all)?.groupValues?.get(1)?.toInt(),
        ingredients = ingredients,
        steps = steps,
        tags = tags,
        sourceUrl = source.url,
        platform = source.platform,
        thumbnailUrl = source.thumbnailUrl,
        rawText = source.rawText,
    )
}
