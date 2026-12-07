package app.snackable.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

enum class Platform(val label: String) { YOUTUBE("YouTube"), TIKTOK("TikTok"), INSTAGRAM("Instagram") }

/** [sourceLine] is the exact line of the original text this ingredient came from ("" when unknown or typed by hand). */
data class Ingredient(val amount: Double?, val unit: String, val name: String, val sourceLine: String = "")

data class Recipe(
    val id: Long = 0,
    val title: String,
    val servings: Int?,
    val totalMinutes: Int?,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    val tags: List<String>,
    val sourceUrl: String,
    val platform: Platform,
    val thumbnailUrl: String?,
    val rawText: String, // title + description + transcript, never discarded
    val favorite: Boolean = false,
    val createdAt: Long = 0,
    val websiteUrl: String? = null, // creator's recipe page the data came from (schema.org JSON-LD), if any
    /** Canonical video id ("youtube:<id>", "tiktok:<id>", "instagram:<shortcode>"); null = not known (yet, or older recipes). */
    val videoKey: String? = null,
    /** Sofort speichern: saved with the link only, the recipe is still being loaded in the background. */
    val pending: Boolean = false,
    /** Loads started for a [pending] recipe; counts the ones a process death interrupted (see RecipeStore). */
    val loadAttempts: Int = 0,
)

/** "Ohne Rezept": loading is over (or never happens) and there is neither an ingredient nor a step. Derived, never stored. */
val Recipe.withoutRecipe get() = !pending && ingredients.isEmpty() && steps.isEmpty()

/** What a platform gives us about a video, before any recipe extraction. */
data class Source(
    val platform: Platform,
    val url: String,
    val title: String,
    val description: String,
    val transcript: String?,
    val thumbnailUrl: String?,
    val author: String?,
) {
    val rawText get() = listOfNotNull(title.takeUnless { description.startsWith(it) }, description, transcript).filter { it.isNotBlank() }.joinToString("\n\n")
}

/**
 * "Rezepttext einfügen" (US10): fills only what [existing] lacks from the [parsed] [pasted] text. Missing ingredients or
 * steps are taken whole; servings, time and the recipe page only when empty. Ingredients and steps already there are never
 * replaced; id, title, photo, source, favourite, tags and creation time stay. The pasted text joins the original text.
 */
fun fillFrom(existing: Recipe, parsed: Recipe, pasted: String): Recipe = existing.copy(
    ingredients = existing.ingredients.ifEmpty { parsed.ingredients },
    steps = existing.steps.ifEmpty { parsed.steps },
    servings = existing.servings ?: parsed.servings,
    totalMinutes = existing.totalMinutes ?: parsed.totalMinutes,
    websiteUrl = existing.websiteUrl ?: parsed.websiteUrl,
    rawText = if (existing.rawText.isEmpty()) pasted else existing.rawText + "\n\n" + pasted,
)

fun Ingredient.scaled(factor: Double) = if (amount == null) this else copy(amount = amount * factor)

private val FRACTIONS = listOf(0.25 to "¼", 1.0 / 3 to "⅓", 0.5 to "½", 2.0 / 3 to "⅔", 0.75 to "¾")

/** German display: 2 → "2", 0.5 → "½", 1.5 → "1 ½", 0.4 → "0,4". */
fun formatAmount(a: Double): String {
    val whole = floor(a)
    val frac = a - whole
    if (frac < 0.01) return whole.toLong().toString()
    FRACTIONS.firstOrNull { abs(it.first - frac) < 0.01 }?.let { (_, sym) ->
        return if (whole == 0.0) sym else "${whole.toLong()} $sym"
    }
    val rounded = (a * 100).roundToLong() / 100.0
    return rounded.toString().trimEnd('0').trimEnd('.').replace('.', ',')
}

fun Ingredient.display() = listOfNotNull(amount?.let(::formatAmount), unit.ifBlank { null }).joinToString(" ")

// ---------- JSON (org.json: part of Android, zero APK cost) ----------

fun Recipe.toJson(): JSONObject = JSONObject()
    .put("id", id).put("title", title)
    .put("servings", servings ?: JSONObject.NULL).put("totalMinutes", totalMinutes ?: JSONObject.NULL)
    .put("ingredients", JSONArray(ingredients.map {
        JSONObject().put("amount", it.amount ?: JSONObject.NULL).put("unit", it.unit).put("name", it.name).put("sourceLine", it.sourceLine)
    }))
    .put("steps", JSONArray(steps)).put("tags", JSONArray(tags))
    .put("sourceUrl", sourceUrl).put("platform", platform.name)
    .put("thumbnailUrl", thumbnailUrl ?: JSONObject.NULL).put("rawText", rawText)
    .put("favorite", favorite).put("createdAt", createdAt).put("websiteUrl", websiteUrl ?: JSONObject.NULL)
    .put("videoKey", videoKey ?: JSONObject.NULL).put("pending", pending).put("loadAttempts", loadAttempts)

fun recipeFromJson(o: JSONObject) = Recipe(
    id = o.getLong("id"),
    title = o.getString("title"),
    servings = o.optIntOrNull("servings"),
    totalMinutes = o.optIntOrNull("totalMinutes"),
    ingredients = o.getJSONArray("ingredients").objects().map(::ingredientFromJson),
    steps = o.getJSONArray("steps").strings(),
    tags = o.getJSONArray("tags").strings(),
    sourceUrl = o.getString("sourceUrl"),
    platform = Platform.valueOf(o.getString("platform")),
    thumbnailUrl = o.optStringOrNull("thumbnailUrl"),
    rawText = o.optString("rawText"),
    favorite = o.optBoolean("favorite"),
    createdAt = o.optLong("createdAt"),
    websiteUrl = o.optStringOrNull("websiteUrl"),
    videoKey = o.optStringOrNull("videoKey"),
    pending = o.optBoolean("pending"),
    loadAttempts = o.optInt("loadAttempts"),
)

fun ingredientFromJson(o: JSONObject) = Ingredient(
    amount = if (o.isNull("amount")) null else o.getDouble("amount"),
    unit = o.optString("unit"),
    name = o.getString("name"),
    sourceLine = o.optString("sourceLine"),
)

fun JSONObject.optIntOrNull(key: String): Int? = if (isNull(key)) null else (opt(key) as? Number)?.toInt()
fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }
fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }

// ---------- File store ----------
// shortcut: whole-file rewrite, fine up to a few thousand recipes; move to SQLite beyond that

fun loadRecipes(file: File): List<Recipe> =
    if (!file.exists()) emptyList() else JSONArray(file.readText()).objects().map(::recipeFromJson)

fun saveRecipes(file: File, recipes: List<Recipe>) {
    val tmp = File(file.path + ".tmp")
    tmp.writeText(JSONArray(recipes.map { it.toJson() }).toString())
    // rename is atomic on the same filesystem: a crash never leaves a half-written recipes.json
    if (!tmp.renameTo(file)) error("rename failed")
}
