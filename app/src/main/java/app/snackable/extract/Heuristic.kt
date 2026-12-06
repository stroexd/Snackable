package app.snackable.extract

import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.Source

// Offline recipe parser (German + English). Invents nothing: every ingredient keeps the line it came from.

private val HASHTAG = Regex("""#([\p{L}\p{N}_]+)""")
private val URL_IN_LINE = Regex("""https?://|www\.""", RegexOption.IGNORE_CASE)
private val FOOTER = Regex(
    """\b(subscribe|abonnier\w*|follow|folg(e|t) mir|newsletter|affiliate|werbung|anzeige|instagram|facebook|pinterest|music|musik)\b""",
    RegexOption.IGNORE_CASE,
)
private const val ING_WORDS = """zutaten|ingredients?|du brauchst|was du brauchst|ihr braucht|einkaufsliste"""
private const val STEP_WORDS = """zubereitung|anleitungen?|so geht'?s|steps|instructions|method|directions|preparation"""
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

private val APPROX = Regex("""^(?:ca\.?|circa|etwa|ungefähr|about|approx\.?|~)\s*(?=\d|[½¼¾⅓⅔⅛])""", RegexOption.IGNORE_CASE)
private val NUMBER_WORDS = listOf("zwei", "drei", "vier", "fünf", "sechs", "sieben", "acht", "neun", "zehn")
    .let { de -> de + listOf("two", "three", "four", "five", "six", "seven", "eight", "nine", "ten") }
private val NUMBER_WORD = Regex("""^(${NUMBER_WORDS.joinToString("|")})\s+""", RegexOption.IGNORE_CASE)
private const val AMOUNT_ANY = """(?:\d+\s+\d+/\d+|\d+/\d+|(?:$DEC)?\s*[½¼¾⅓⅔⅛]|$DEC)(?:\s*[-–]\s*$DEC)?"""
/** "Rote Linsen 200 g", "Zwiebel 1", "Mehl: 500 g" – amount (and unit) after the name. */
private val TRAILING_AMOUNT = Regex("""^(.*?\p{L}.*?)[\s:,–-]+($AMOUNT_ANY)\s*([\p{L}.]*)$""")

private val NOT_AMOUNT = Regex("""(?:typ|type|nr\.?|stufe|größe|size)$""", RegexOption.IGNORE_CASE) // "Mehl Type 405"

/** Trailing emoji, bullets and punctuation ("Feta 🧀", "Salz.") – brackets and quotes stay. */
private fun trimDecoration(s: String) = s.trimEnd { isDecoration(it.code) && it !in ")\"”%" }

/** "1 ½ cups sugar" → (1.5, "cups", "sugar"); "Salz und Pfeffer" → (null, "", "Salz und Pfeffer"). */
fun parseIngredientLine(line: String): Ingredient {
    val text = trimDecoration(line.trim()).replace(APPROX, "")
    NUMBER_WORD.find(text)?.let { w -> return parseIngredientLine("${NUMBER_WORDS.indexOf(w.groupValues[1].lowercase()) % 9 + 2} ${text.substring(w.range.last + 1)}") }
    val m = AMOUNT.find(text) ?: return TRAILING_AMOUNT.matchEntire(text)
        ?.takeIf { (it.groupValues[3].isEmpty() || UNIT.matches(it.groupValues[3])) && !NOT_AMOUNT.containsMatchIn(it.groupValues[1]) }
        ?.let { parseIngredientLine("${it.groupValues[2]} ${it.groupValues[3]} ${it.groupValues[1]}") }
        ?: Ingredient(null, "", text)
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

// Web captions (TikTok) arrive with their line breaks flattened to spaces: "Zutaten: - 400 g Pasta - 200 g Feta Zubereitung: - …".
private val INLINE_BULLET = Regex("""\s+(?=[-–•*]\s|[▪▫◦]\uFE0F?)""")
// A header mid-line: "Zutaten:", "Zutaten für den Teig:", or a bare "Anleitungen" right before a bullet.
private val INLINE_HEADER = Regex(
    """\s+(?=[^\s\p{L}\d]{0,4}(?:(?:$ING_WORDS|$STEP_WORDS)\b[^:\n]{0,30}:|(?:$ING_WORDS|$STEP_WORDS)\s+(?:[-–•*]\s|[▪▫◦])))""",
    RegexOption.IGNORE_CASE,
)
private val WIDE_GAP = Regex("""\s{2,}""") // where the app had a line break, the web caption often keeps two spaces

/** Puts the line breaks back before bullets and section headers, but only in long lines that clearly hold a flattened list. */
fun unflatten(text: String): String = text.lines().joinToString("\n") { line ->
    if (line.length < 100 || INLINE_BULLET.findAll(line).count() < 2 && !INLINE_HEADER.containsMatchIn(line) && WIDE_GAP.findAll(line).count() < 2) line
    else line.replace(WIDE_GAP, "\n").replace(INLINE_HEADER, "\n").replace(INLINE_BULLET, "\n").lines().joinToString("\n") { it.trim() }
}

// TikTok/Instagram have no title: the caption's first line stands in, and a long one is a whole caption, not a name.
// Then keep its first phrase ("Pasta Aglio e Olio 🍝 Schnell, …" → "Pasta Aglio e Olio"). YouTube titles are real titles.
private const val TITLE_MAX = 60
private const val YOUTUBE_TITLE_MAX = 100
private val TITLE_END = Regex("""[.!?](?=\s)|\s*[^\s\p{L}\d(),&'’-]{1,}\s""")

fun cleanTitle(title: String, max: Int = TITLE_MAX): String {
    val t = stripDecoration(title.lineSequence().firstOrNull().orEmpty().replace(HASHTAG, "").replace(Regex("""\s+"""), " ")).first
    val short = if (t.length <= max) t else {
        val phrase = TITLE_END.find(t)?.takeIf { t.substring(0, it.range.first).trim().contains(' ') }?.let { t.substring(0, it.range.first + (if (it.value.first() in ".!?") 1 else 0)) }
        phrase?.takeIf { it.length <= max } ?: t.take(max + 1).substringBeforeLast(' ')
    }
    return short.trimEnd { isDecoration(it.code) && it != ')' && it != '!' }.ifBlank { "Rezept" }
}

fun hashtags(text: String) = HASHTAG.findAll(text).map { it.groupValues[1] }.distinct().toList()

fun parseRecipe(source: Source): Recipe {
    val text = unflatten(source.description)
    val ingredients = mutableListOf<Ingredient>()
    val steps = mutableListOf<String>()
    val kept = mutableListOf<String>() // lines without links/footer, for the prose fallback
    var mode = Mode.NONE
    var lastNumberedIngredient = 0

    for (raw in text.lines()) {
        val noTags = raw.replace(HASHTAG, "").trim()
        if (noTags.isEmpty()) continue
        if (URL_IN_LINE.containsMatchIn(noTags) || FOOTER.containsMatchIn(noTags)) {
            mode = Mode.NONE
            continue
        }
        kept += noTags
        val (line, bulleted) = stripDecoration(noTags)
        if (line.isEmpty()) continue
        fun ingredient(s: String) = parseIngredientLine(s).copy(sourceLine = raw.trim())

        val marker = STEP_MARKERS.firstNotNullOfOrNull { it.find(line) }
        val header = HEADER.find(line)
        when {
            marker != null -> {
                val rest = line.substring(marker.range.last + 1).trim()
                val n = Regex("""\d+""").find(marker.value)!!.value.toInt()
                val ing = ingredient(rest)
                // "1. 800 g Tomaten" under "Zutaten:" is an ingredient; "1. Alles verrühren" ends the list.
                if (mode == Mode.INGREDIENTS && rest.isNotEmpty() &&
                    (lastNumberedIngredient > 0 && n == lastNumberedIngredient + 1 || ing.amount != null && rest.split(' ').size <= 5)
                ) {
                    ingredients += ing
                    lastNumberedIngredient = n
                } else {
                    rest.takeIf { it.isNotEmpty() }?.let(steps::add)
                    mode = Mode.STEPS
                }
            }
            header != null -> {
                val isIng = ING_HEADER.containsMatchIn(header.groupValues[1])
                mode = if (isIng) Mode.INGREDIENTS else Mode.STEPS
                lastNumberedIngredient = 0
                val inline = header.groupValues[3].trim()
                if (inline.isNotEmpty()) {
                    // Split on list commas, not decimal ones ("1,5 kg"); "(Für 2 Portionen)" is a note, not an ingredient.
                    if (isIng) inline.split(Regex("""(?<!\d),|,(?!\d)|;""")).map { it.trim() }
                        .filter { it.isNotEmpty() && !(it.startsWith('(') && it.endsWith(')')) }.forEach { ingredients += ingredient(it) }
                    else steps += inline
                }
            }
            line.endsWith(':') -> Unit // sub-heading like "Für die Soße:"
            mode == Mode.STEPS -> steps += line
            // Instructions written as prose right after the list, without a "Zubereitung" header: a sentence, not a list entry.
            mode == Mode.INGREDIENTS && line.split(' ').size > 6 && line.trimEnd().last() in ".!" &&
                COOK_VERB.containsMatchIn(line) && !AMOUNT.containsMatchIn(line.replace(APPROX, "")) -> {
                steps += line
                mode = Mode.STEPS
            }
            mode == Mode.INGREDIENTS -> if (line.length <= 80) ingredients += ingredient(line)
            else -> {
                // Outside any section only clear ingredient lines (amount first) count, so intro prose is ignored.
                val ing = ingredient(line)
                val words = line.split(' ').size
                if (AMOUNT.containsMatchIn(line.replace(APPROX, "")) && line.length <= 60 && (bulleted || ing.unit.isNotEmpty() || words <= 4)) ingredients += ing
            }
        }
    }
    if (ingredients.isEmpty() && steps.isEmpty()) parseProse(kept.joinToString("\n"), ingredients, steps)

    val all = source.title + "\n" + text
    return Recipe(
        // A caption that opens with "Zutaten:" has no name in it; then say whose recipe it is rather than guess one.
        title = cleanTitle(unflatten(source.title), if (source.platform == Platform.YOUTUBE) YOUTUBE_TITLE_MAX else TITLE_MAX).takeUnless { HEADER.containsMatchIn(it) }
            ?: source.author?.let { "Rezept von $it" } ?: "Rezept",
        servings = SERVINGS.firstNotNullOfOrNull { it.find(all) }?.groupValues?.get(1)?.toInt()?.takeIf { it > 0 },
        totalMinutes = TOTAL_TIME.find(all)?.groupValues?.get(1)?.toInt(),
        ingredients = ingredients,
        steps = steps,
        tags = hashtags(source.title + "\n" + text),
        sourceUrl = source.url,
        platform = source.platform,
        thumbnailUrl = source.thumbnailUrl,
        rawText = source.rawText,
    )
}

// ---------- prose captions ("Du brauchst nur Bananen, zwei Eier … Alles mischen und braten.") ----------

// Abbreviations ("1 Std. gehen lassen", "ca. 3 EL") do not end a sentence.
private val SENTENCE = Regex("""(?<=[.!?])(?<!\b(?:Std|Min|ca|Pck|Msp|bzw|evtl|ggf|Nr|Gr|EL|TL|tbsp|tsp|oz)\.)\s+|\n+""")
private val NEED = Regex("""\b(?:du brauchst|ihr braucht|man braucht|you need|you'll need|zutaten)\b(?:\s+(?:nur|only|just))?\s*:?\s*""", RegexOption.IGNORE_CASE)
private val LIST_SEP = Regex(""",|\s+(?:und|and|sowie|&)\s+""")
private val MENTION = Regex("""(?<![\p{L}\d.,/])$AMOUNT_ANY(?=\s*\p{L})""")
private val NOT_FOOD = Regex(
    """(?:grad|min\.?|minuten|minutes|mins|std\.?|stunden|hours?|sek|sekunden|seconds|personen|portionen|leute|people|servings|tage|days|mal|x|stufe)""",
    RegexOption.IGNORE_CASE,
)
private val COOK_VERB = Regex(
    """\b(?:misch|vermisch|vermeng|verrühr|rühr|brat|anbrat|back|koch|schneid|hack|würfel|geben\b|köchel|püri|mix|verquirl|schlag|servier|knet|verknet|""" +
        """abgieß|unterheb|bestreu|würz|erhitz|garnier|stir|fry|bake|boil|cook|chop|add|whisk|blend|serve|heat|simmer|season|pour|knead)""",
    RegexOption.IGNORE_CASE,
)

/**
 * "500 g Mehl", "350 ml lauwarmem Wasser", "2 Eiern", "2 cups flour" inside a sentence → the words as written.
 * German nouns are capitalised, so up to two lowercase adjectives are skipped to reach one; without a unit a noun is required.
 */
private fun mention(amount: String, after: String): Ingredient? {
    val words = after.trim().split(Regex("""\s+""")).take(4)
    val unit = words.firstOrNull()?.takeIf { UNIT.matches(it.trimEnd(',', ';', ':', '!', '?')) }
    val rest = if (unit != null) words.drop(1) else words
    val nameWords = mutableListOf<String>()
    for (w in rest.take(3)) {
        val word = w.trimEnd(',', '.', ';', ':', '!', '?', ')')
        if (word.isEmpty() || !word[0].isLetter()) break
        nameWords += word
        if (word[0].isUpperCase() || w != word) break // noun reached, or the phrase ends at punctuation
    }
    val noun = nameWords.lastOrNull { it[0].isUpperCase() }
    val name = when {
        noun != null -> nameWords.subList(0, nameWords.indexOf(noun) + 1).joinToString(" ")
        unit != null -> nameWords.firstOrNull() ?: return null // English: "2 cups flour"
        else -> return null
    }
    if (NOT_FOOD.matches(name)) return null
    return parseIngredientLine(listOfNotNull(amount, unit, name).joinToString(" "))
}

/** Only text that is literally there: listed items after "Du brauchst", amount mentions, sentences with a cooking verb. */
private fun parseProse(text: String, ingredients: MutableList<Ingredient>, steps: MutableList<String>) {
    for (raw in text.split(SENTENCE)) {
        val sentence = raw.trim().takeIf { it.isNotEmpty() } ?: continue
        val need = NEED.find(sentence)
        if (need != null) {
            sentence.substring(need.range.last + 1).trimEnd('.', '!', ' ').split(LIST_SEP).map { stripDecoration(it.trim()).first }
                .filter { it.isNotEmpty() && it.split(' ').size <= 5 }
                .forEach { ingredients += parseIngredientLine(it).copy(sourceLine = sentence) }
            continue
        }
        for (m in MENTION.findAll(sentence)) {
            val ing = mention(m.value, sentence.substring(m.range.last + 1)) ?: continue
            if (ingredients.none { it.name == ing.name }) ingredients += ing.copy(sourceLine = sentence)
        }
        if (COOK_VERB.containsMatchIn(sentence) && sentence.split(' ').size >= 2) steps += sentence
    }
    if (ingredients.isEmpty()) steps.clear() // chatty caption with a verb but no food: not a recipe
}
