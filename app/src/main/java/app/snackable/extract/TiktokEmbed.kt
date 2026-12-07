package app.snackable.extract

import org.json.JSONObject

private val EMBED_STATE = Regex(
    """<script[^>]*id="__FRONTITY_CONNECT_STATE__"[^>]*>(.*?)</script>""",
    RegexOption.DOT_MATCHES_ALL,
)
private val VIDEO_ID = Regex("""\d{8,25}""")

/**
 * TikTok's creator embed page (`tiktok.com/embed/@handle`) → the video ids of the creator, newest first, nothing else.
 * Of `__FRONTITY_CONNECT_STATE__` only the `id` of each entry of `source.data["/embed/@…"].videoList` is read; captions,
 * numbers and `playAddr` are never looked at (Entscheidung §1). The page lists pinned videos first, so the ids are sorted
 * by their value: TikTok ids grow with time.
 *
 * Returns null when the structure is not there (captcha page, changed layout): the caller then rests TikTok for 24 h.
 * An empty list is a valid answer (creator without videos).
 */
fun parseTiktokEmbedIds(html: String): List<String>? {
    val data = EMBED_STATE.find(html)?.groupValues?.get(1) ?: return null
    val entries = try {
        val all = JSONObject(data).optJSONObject("source")?.optJSONObject("data") ?: return null
        val page = all.keys().asSequence().firstOrNull { it.startsWith("/embed/") && all.optJSONObject(it)?.has("videoList") == true } ?: return null
        all.getJSONObject(page).optJSONArray("videoList") ?: return null
    } catch (_: Exception) {
        return null
    }
    val ids = (0 until entries.length()).mapNotNull { i -> entries.optJSONObject(i)?.optString("id")?.takeIf { VIDEO_ID.matches(it) } }
    if (entries.length() > 0 && ids.isEmpty()) return null // entries without a usable id: the format changed
    return ids.distinct().sortedWith(compareByDescending<String> { it.length }.thenByDescending { it })
}
