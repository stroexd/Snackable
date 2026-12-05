package app.snackable.extract

import app.snackable.data.Recipe
import app.snackable.data.Source
import app.snackable.data.ingredientFromJson
import app.snackable.data.objects
import app.snackable.data.optIntOrNull
import app.snackable.data.strings
import org.json.JSONArray
import org.json.JSONObject

const val CLAUDE_MODEL = "claude-opus-5-5"
private const val MAX_INPUT_CHARS = 20_000

private const val SYSTEM_PROMPT =
    "Du extrahierst ein Kochrezept aus Titel, Beschreibung und ggf. Transkript eines Kurzvideos. " +
        "Erfinde nichts: übernimm nur Zutaten, Mengen und Schritte, die im Text stehen. " +
        "Behalte die Sprache des Originals bei. amount ist eine Zahl (Brüche als Dezimalzahl, z. B. 0.5) oder null; " +
        "unit ist die Einheit wie im Text (z. B. g, EL, cups) oder ein leerer String; name ist die Zutat ohne Menge. " +
        "steps sind die Arbeitsschritte ohne Nummerierung. tags sind die Hashtags ohne #. " +
        "Steht kein Rezept im Text, gib leere Listen zurück."

private fun nullable(type: String) = JSONObject().put("type", JSONArray(listOf(type, "null")))
private fun strictObject(props: JSONObject) = JSONObject()
    .put("type", "object")
    .put("additionalProperties", false)
    .put("required", JSONArray(props.keys().asSequence().toList()))
    .put("properties", props)
private fun arrayOf(items: JSONObject) = JSONObject().put("type", "array").put("items", items)
private val STRING get() = JSONObject().put("type", "string")

private fun recipeSchema() = strictObject(
    JSONObject()
        .put("title", STRING)
        .put("servings", nullable("integer"))
        .put("totalMinutes", nullable("integer"))
        .put("ingredients", arrayOf(strictObject(JSONObject().put("amount", nullable("number")).put("unit", STRING).put("name", STRING))))
        .put("steps", arrayOf(STRING))
        .put("tags", arrayOf(STRING)),
)

/** Transcript is cut first; the full text is always kept in Recipe.rawText. */
fun claudeUserContent(source: Source): String {
    val head = "Titel: ${source.title}\n\nBeschreibung:\n${source.description}".take(MAX_INPUT_CHARS)
    val room = MAX_INPUT_CHARS - head.length
    val transcript = source.transcript?.takeIf { room > 100 }?.let { "\n\nTranskript:\n" + it.take(room - 20) }.orEmpty()
    return head + transcript
}

// No temperature/top_p/top_k (400 on this API version) and no `thinking` field (disabling is a 400 on this model).
fun buildRequestJson(source: Source): String = JSONObject()
    .put("model", CLAUDE_MODEL)
    .put("max_tokens", 16000)
    .put("fallbacks", "default")
    .put("output_config", JSONObject().put("effort", "low").put("format", JSONObject().put("type", "json_schema").put("schema", recipeSchema())))
    .put("system", SYSTEM_PROMPT)
    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", claudeUserContent(source))))
    .toString()

/** Messages API response → Recipe, or null (refusal, max_tokens, bad JSON) so the caller uses the heuristic. */
fun parseResponse(body: String, source: Source): Recipe? = runCatching {
    val o = JSONObject(body)
    if (o.optString("stop_reason") != "end_turn") return null
    val text = o.getJSONArray("content").objects().first { it.optString("type") == "text" }.getString("text")
    val r = JSONObject(text)
    Recipe(
        title = r.getString("title").ifBlank { cleanTitle(source.title) },
        servings = r.optIntOrNull("servings")?.takeIf { it > 0 },
        totalMinutes = r.optIntOrNull("totalMinutes")?.takeIf { it > 0 },
        ingredients = r.getJSONArray("ingredients").objects().map(::ingredientFromJson),
        steps = r.getJSONArray("steps").strings().filter { it.isNotBlank() },
        tags = r.getJSONArray("tags").strings().map { it.removePrefix("#") },
        sourceUrl = source.url,
        platform = source.platform,
        thumbnailUrl = source.thumbnailUrl,
        rawText = source.rawText,
    )
}.getOrNull()

/** Throws HttpException (401 bad key, 429, 5xx) or IOException; returns null when Claude gave no usable recipe. */
fun extractWithClaude(apiKey: String, source: Source): Recipe? {
    val res = http(
        "https://api.anthropic.com/v1/messages",
        headers = mapOf(
            "content-type" to "application/json",
            "x-api-key" to apiKey,
            "anthropic-version" to "2026-10-21",
            "anthropic-beta" to "server-side-fallback-2026-07-01",
        ),
        body = buildRequestJson(source),
        readTimeoutMs = 90_000,
    )
    return parseResponse(res.body, source)
}
