package app.snackable.extract

import app.snackable.data.Recipe
import app.snackable.data.Source
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URI

// "Rezept im Bio": the caption links the creator's website, which carries the exact recipe as schema.org JSON-LD.

private val LINK = Regex("""https?://[^\s<>"'„“”)]+""")
private val SOCIAL = Regex(
    """(^|\.)(youtube\.com|youtu\.be|tiktok\.com|instagram\.com|facebook\.com|fb\.me|fb\.com|twitter\.com|x\.com|threads\.net|""" +
        """pinterest\.[a-z.]+|pin\.it|linktr\.ee|snapchat\.com|twitch\.tv|spotify\.com|patreon\.com|paypal\.\w+|amzn\.to|amazon\.[a-z.]+|""" +
        """whatsapp\.com|t\.me|discord\.gg|apple\.com|google\.com|goo\.gl)$""",
    RegexOption.IGNORE_CASE,
)
private val RECIPE_HINT = Regex("""rezept|recipe|blog""", RegexOption.IGNORE_CASE)

/** Blocking: "Rezept im Bio" first (the creator's own page is exact), else the caption heuristic. */
fun recipeFrom(source: Source): Recipe = recipeLinks(source.description).firstNotNullOfOrNull { link ->
    runCatching { http(link).let { parseJsonLdRecipe(it.body, source, it.url) } }.getOrNull()
} ?: parseRecipe(source)

/** Up to [max] non-social links from a caption; links on a line that says "Rezept"/"recipe" first. */
fun recipeLinks(text: String, max: Int = 2): List<String> = text.lines()
    .flatMap { line -> LINK.findAll(line).map { it.value.trimEnd('.', ',', '!', '?', ';', ':') to RECIPE_HINT.containsMatchIn(line) } }
    .filter { (url, _) -> runCatching { URI(url).host }.getOrNull()?.let { !SOCIAL.containsMatchIn(it) } ?: false }
    .sortedByDescending { it.second } // stable: keeps caption order within each group
    .map { it.first }.distinct().take(max)

private val LD_SCRIPT = Regex(
    """<script[^>]*type\s*=\s*["']?application/ld\+json["']?[^>]*>(.*?)</script>""",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
)
private val TAG = Regex("""<[^>]+>""")
private val DURATION = Regex("""P(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:[\d.]+S)?)?""", RegexOption.IGNORE_CASE)

/** The first schema.org Recipe in the page's JSON-LD (plain, array or @graph), or null. Social [source] stays the source. */
fun parseJsonLdRecipe(html: String, source: Source, pageUrl: String): Recipe? {
    val node = LD_SCRIPT.findAll(html).firstNotNullOfOrNull { m ->
        runCatching { findRecipe(JSONTokener(m.groupValues[1].trim()).nextValue()) }.getOrNull()
    } ?: return null
    val ingredients = node.optJSONArray("recipeIngredient") ?: node.optJSONArray("ingredients")
    val parsed = (0 until (ingredients?.length() ?: 0)).map { clean(ingredients!!.optString(it)) }.filter { it.isNotEmpty() }
        .map { parseIngredientLine(it).copy(sourceLine = it) }
    val steps = instructions(node.opt("recipeInstructions"))
    if (parsed.isEmpty() && steps.isEmpty()) return null
    return Recipe(
        title = clean(node.optString("name")).ifEmpty { cleanTitle(source.title) },
        servings = yieldOf(node.opt("recipeYield")),
        totalMinutes = minutes(node.optString("totalTime"))
            ?: listOfNotNull(minutes(node.optString("prepTime")), minutes(node.optString("cookTime"))).takeIf { it.isNotEmpty() }?.sum(),
        ingredients = parsed,
        steps = steps,
        tags = hashtags(source.title + "\n" + source.description),
        sourceUrl = source.url,
        platform = source.platform,
        thumbnailUrl = image(node.opt("image")) ?: source.thumbnailUrl,
        rawText = source.rawText,
        websiteUrl = pageUrl,
    )
}

private fun isRecipe(o: JSONObject) = when (val t = o.opt("@type")) {
    is String -> t == "Recipe"
    is JSONArray -> (0 until t.length()).any { t.optString(it) == "Recipe" }
    else -> false
}

/** Depth-first: covers top-level arrays, "@graph" and nesting like "mainEntity". */
private fun findRecipe(v: Any?): JSONObject? = when (v) {
    is JSONObject -> if (isRecipe(v)) v else v.keys().asSequence().firstNotNullOfOrNull { findRecipe(v.opt(it)) }
    is JSONArray -> (0 until v.length()).firstNotNullOfOrNull { findRecipe(v.opt(it)) }
    else -> null
}

private fun clean(s: String) = decodeHtmlEntities(s.replace(TAG, " ")).replace(Regex("""\s+"""), " ").trim()

/** Strings, HowToStep {text|name}, HowToSection {itemListElement}, or one string with line breaks. */
private fun instructions(v: Any?): List<String> = when (v) {
    is String -> decodeHtmlEntities(v.replace(Regex("""<br\s*/?>|</p>|</li>""", RegexOption.IGNORE_CASE), "\n"))
        .lines().map(::clean).filter { it.isNotEmpty() }
    is JSONArray -> (0 until v.length()).flatMap { instructions(v.opt(it)) }
    is JSONObject -> v.optJSONArray("itemListElement")?.let(::instructions)
        ?: listOf(clean(v.optString("text").ifBlank { v.optString("name") })).filter { it.isNotEmpty() }
    else -> emptyList()
}

private fun yieldOf(v: Any?): Int? = when (v) {
    is Number -> v.toInt()
    is String -> Regex("""\d+""").find(v)?.value?.toIntOrNull()
    is JSONArray -> (0 until v.length()).firstNotNullOfOrNull { yieldOf(v.opt(it)) }
    else -> null
}?.takeIf { it in 1..99 }

/** ISO-8601 duration ("PT1H30M", "P0DT0H45M") → minutes. */
fun minutes(iso: String): Int? {
    val m = DURATION.matchEntire(iso.trim())?.takeIf { iso.isNotBlank() } ?: return null
    val (d, h, min) = m.destructured
    return ((d.toIntOrNull() ?: 0) * 1440 + (h.toIntOrNull() ?: 0) * 60 + (min.toIntOrNull() ?: 0)).takeIf { it > 0 }
}

private fun image(v: Any?): String? = when (v) {
    is String -> v.ifBlank { null }
    is JSONArray -> (0 until v.length()).firstNotNullOfOrNull { image(v.opt(it)) }
    is JSONObject -> v.optString("url").ifBlank { null }
    else -> null
}
