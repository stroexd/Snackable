package app.snackable.extract

import app.snackable.data.Platform
import app.snackable.data.Source
import app.snackable.data.objects
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int) : IOException("HTTP $code")

/** The platform did not give us the caption (Instagram login wall, 429): the user pastes it. */
class NeedsManualText : Exception()

private val PAGE_HEADERS = mapOf(
    "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    "Accept" to "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8",
    "Accept-Language" to "de-DE,de;q=0.9,en;q=0.8",
)

class HttpResponse(val url: String, val body: String)

/**
 * GET (or POST when [body] is set). Redirects are followed by hand (max 5) because
 * HttpURLConnection does not follow http↔https or cross-host hops reliably.
 */
fun http(
    url: String,
    headers: Map<String, String> = PAGE_HEADERS,
    body: String? = null,
    readTimeoutMs: Int = 15_000,
): HttpResponse {
    var current = url
    repeat(6) {
        val c = URL(current).openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = readTimeoutMs
            headers.forEach(c::setRequestProperty)
            if (body != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = c.responseCode
            val location = c.getHeaderField("Location")
            if (code in 300..399 && location != null && body == null) {
                current = URL(URL(current), location).toString()
                return@repeat
            }
            if (code !in 200..299) throw HttpException(code)
            return HttpResponse(current, c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }
    throw IOException("too many redirects")
}

/**
 * Follows the redirects of [url] (headers only, no page body) and returns the canonical key of where it ends up.
 * For `vm.`/`vt.` short links; null if the target is no video link or the network fails.
 */
fun resolveVideoKey(url: String): String? {
    canonicalVideoKey(url)?.let { return it }
    var current = url
    return runCatching {
        repeat(6) {
            val c = URL(current).openConnection() as HttpURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 10_000
                c.readTimeout = 10_000
                PAGE_HEADERS.forEach(c::setRequestProperty)
                val location = c.getHeaderField("Location")
                if (c.responseCode in 300..399 && location != null) current = URL(URL(current), location).toString()
                else return@runCatching canonicalVideoKey(current)
            } finally {
                c.disconnect()
            }
        }
        canonicalVideoKey(current)
    }.getOrNull()
}

/** Network entry point: URL → Source. Throws IOException (offline/unreachable) or NeedsManualText. */
fun fetchSource(url: String): Source = when (detectPlatform(url)) {
    Platform.YOUTUBE -> {
        val id = youtubeId(url)!!
        val page = parseYoutubePage(
            http("https://www.youtube.com/watch?v=$id&hl=de", PAGE_HEADERS + ("Cookie" to "CONSENT=YES+1; SOCS=CAI")).body,
            url,
        )
        // Transcript is best effort: failures are silent.
        val transcript = page.captionUrl?.let { runCatching { parseCaptionsJson3(http(it).body) }.getOrNull() }
        page.source.copy(transcript = transcript)
    }
    Platform.TIKTOK -> {
        parseTiktokPage(http(url).body, url) // follows vm./vt. short links
    }
    Platform.INSTAGRAM -> {
        val html = try {
            http(url).body
        } catch (_: HttpException) {
            throw NeedsManualText()
        }
        parseInstagramMeta(html, url)
    }
    null -> throw IllegalArgumentException("unsupported link")
}

// ---------- pure parsers (no I/O) ----------

class YoutubePage(val source: Source, val captionUrl: String?)

fun parseYoutubePage(html: String, url: String): YoutubePage {
    val json = extractJsonObject(html, Regex("""ytInitialPlayerResponse\s*=\s*\{""")) ?: throw IOException("no player response")
    val o = JSONObject(json)
    val vd = o.optJSONObject("videoDetails") ?: throw IOException("video unavailable")
    val thumbs = vd.optJSONObject("thumbnail")?.optJSONArray("thumbnails")?.objects().orEmpty()
    val tracks = o.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")
        ?.optJSONArray("captionTracks")?.objects().orEmpty()
    val track = tracks.firstOrNull { it.optString("languageCode").startsWith("de") }
        ?: tracks.firstOrNull { it.optString("languageCode").startsWith("en") }
        ?: tracks.firstOrNull()
    return YoutubePage(
        Source(
            platform = Platform.YOUTUBE,
            url = url,
            title = vd.optString("title"),
            description = vd.optString("shortDescription"),
            transcript = null,
            thumbnailUrl = thumbs.lastOrNull()?.optString("url")?.ifBlank { null },
            author = vd.optString("author").ifBlank { null },
        ),
        track?.optString("baseUrl")?.ifBlank { null }?.let { "$it&fmt=json3" },
    )
}

/** Cuts the `{...}` that starts where [start] matches (its last char must be `{`), aware of strings and escapes. */
fun extractJsonObject(text: String, start: Regex): String? {
    val from = start.find(text)?.range?.last ?: return null
    var depth = 0
    var inString = false
    var i = from
    while (i < text.length) {
        val ch = text[i]
        if (inString) {
            if (ch == '\\') i++ else if (ch == '"') inString = false
        } else when (ch) {
            '"' -> inString = true
            '{' -> depth++
            '}' -> if (--depth == 0) return text.substring(from, i + 1)
        }
        i++
    }
    return null
}

/** YouTube timedtext `fmt=json3` → plain transcript. */
fun parseCaptionsJson3(json: String): String? {
    val events = JSONObject(json).optJSONArray("events")?.objects().orEmpty()
    return events.flatMap { e -> e.optJSONArray("segs")?.objects().orEmpty().map { it.optString("utf8") } }
        .joinToString("").replace(Regex("""\s+"""), " ").trim().ifBlank { null }
}

private val TIKTOK_DATA = Regex(
    """<script[^>]*id="__UNIVERSAL_DATA_FOR_REHYDRATION__"[^>]*>(.*?)</script>""",
    RegexOption.DOT_MATCHES_ALL,
)

/**
 * TikTok video page → caption. Since 2026 the oEmbed API no longer returns the caption, but the page embeds it as JSON.
 * The web caption has its line breaks flattened to spaces; the heuristic splits inline lists itself.
 */
fun parseTiktokPage(html: String, url: String): Source {
    val data = TIKTOK_DATA.find(html)?.groupValues?.get(1) ?: throw IOException("no tiktok data")
    val item = JSONObject(data).optJSONObject("__DEFAULT_SCOPE__")?.optJSONObject("webapp.video-detail")
        ?.optJSONObject("itemInfo")?.optJSONObject("itemStruct") ?: throw IOException("video unavailable")
    val caption = item.optString("desc").trim()
    return Source(
        platform = Platform.TIKTOK,
        url = url,
        title = caption.lineSequence().firstOrNull().orEmpty(),
        description = caption,
        transcript = null,
        thumbnailUrl = item.optJSONObject("video")?.optString("cover")?.ifBlank { null },
        author = item.optJSONObject("author")?.optString("nickname")?.ifBlank { null },
    )
}

private val META_RE = Regex("""<meta\s[^>]*>""", RegexOption.IGNORE_CASE)
private val ATTR_RE = Regex("""([\w:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")

/** `<meta property|name=… content=…>` → map, attribute order independent, entities decoded. */
fun metaTags(html: String): Map<String, String> = META_RE.findAll(html).mapNotNull { tag ->
    val attrs = ATTR_RE.findAll(tag.value).associate { it.groupValues[1].lowercase() to (it.groupValues[2] + it.groupValues[3]) }
    val key = attrs["property"] ?: attrs["name"] ?: return@mapNotNull null
    attrs["content"]?.let { key to decodeHtmlEntities(it) }
}.toMap()

/** Throws [NeedsManualText] when Instagram hides the caption (login wall). */
fun parseInstagramMeta(html: String, url: String): Source = metaTags(html).let { instagramSource(it["og:description"], it["og:image"], url) }

/** Instagram's preview tags → Source; the same tags come from plain HTML or from a page rendered in a WebView. */
fun instagramSource(ogDescription: String?, ogImage: String?, url: String): Source {
    val desc = ogDescription?.takeIf { it.isNotBlank() } ?: throw NeedsManualText()
    val caption = stripInstagramPrefix(desc)
    return Source(
        platform = Platform.INSTAGRAM,
        url = url,
        title = caption.lineSequence().firstOrNull().orEmpty(),
        description = caption,
        transcript = null,
        thumbnailUrl = ogImage?.ifBlank { null },
        author = null,
    )
}

private val IG_QUOTED = Regex("""^[^:\n]{0,200}:\s*["“„](.*)["”“]\s*\.?\s*$""", RegexOption.DOT_MATCHES_ALL)

/** `1,234 likes, 56 comments - koch on May 1, 2026: "Caption"` → `Caption` (also German). */
fun stripInstagramPrefix(desc: String): String {
    IG_QUOTED.find(desc)?.let { return it.groupValues[1].trim() }
    return if (desc.firstOrNull()?.isDigit() == true && ": " in desc) desc.substringAfter(": ").trim() else desc.trim()
}

private val ENTITY_RE = Regex("""&(#[xX][0-9a-fA-F]+|#\d+|[a-zA-Z]+);""")
private val NAMED = mapOf(
    "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
    "auml" to "ä", "ouml" to "ö", "uuml" to "ü", "Auml" to "Ä", "Ouml" to "Ö", "Uuml" to "Ü", "szlig" to "ß",
    "eacute" to "é", "egrave" to "è", "hellip" to "…", "ndash" to "–", "mdash" to "—",
    "laquo" to "«", "raquo" to "»", "bdquo" to "„", "ldquo" to "“", "rdquo" to "”", "lsquo" to "‘", "rsquo" to "’",
    "frac12" to "½", "frac14" to "¼", "frac34" to "¾", "deg" to "°",
)

/** Single pass, so `&amp;quot;` becomes `&quot;` (not `"`), like a browser. */
fun decodeHtmlEntities(s: String): String = ENTITY_RE.replace(s) { m ->
    val e = m.groupValues[1]
    when {
        e.startsWith("#x") || e.startsWith("#X") -> codePoint(e.drop(2).toIntOrNull(16))
        e.startsWith("#") -> codePoint(e.drop(1).toIntOrNull())
        else -> NAMED[e]
    } ?: m.value
}

private fun codePoint(cp: Int?) = cp?.takeIf(Character::isValidCodePoint)?.let { String(Character.toChars(it)) }
