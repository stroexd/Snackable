package app.snackable.extract

import org.json.JSONObject

private val EMBED_STATE = Regex(
    """<script[^>]*id="__FRONTITY_CONNECT_STATE__"[^>]*>(.*?)</script>""",
    RegexOption.DOT_MATCHES_ALL,
)
private val VIDEO_ID = Regex("""\d{8,25}""")

/** One video of the creator embed: its [id] and, for the loading state only, the preview image [coverUrl] (https, or null). */
class TiktokVideo(val id: String, val coverUrl: String?)

/** [parseTiktokEmbed] reduced to the ids. */
fun parseTiktokEmbedIds(html: String): List<String>? = parseTiktokEmbed(html)?.map { it.id }

/**
 * TikTok's creator embed page (`tiktok.com/embed/@handle`) → the videos of the creator, newest first, nothing else.
 * Of `__FRONTITY_CONNECT_STATE__` only `id` and `coverUrl` of each entry of `source.data["/embed/@…"].videoList` are read;
 * captions, numbers and `playAddr` are never looked at (Entscheidung §1, §6.4 Nr. 2). The page lists pinned videos first, so
 * the entries are sorted by id value: TikTok ids grow with time.
 *
 * Returns null when the structure is not there (captcha page, changed layout): the caller then rests TikTok for 24 h.
 * An empty list is a valid answer (creator without videos).
 */
fun parseTiktokEmbed(html: String): List<TiktokVideo>? {
    val data = EMBED_STATE.find(html)?.groupValues?.get(1) ?: return null
    val entries = try {
        val all = JSONObject(data).optJSONObject("source")?.optJSONObject("data") ?: return null
        val page = all.keys().asSequence().firstOrNull { it.startsWith("/embed/") && all.optJSONObject(it)?.has("videoList") == true } ?: return null
        all.getJSONObject(page).optJSONArray("videoList") ?: return null
    } catch (_: Exception) {
        return null
    }
    val videos = (0 until entries.length()).mapNotNull { i ->
        val o = entries.optJSONObject(i) ?: return@mapNotNull null
        val id = o.optString("id").takeIf { VIDEO_ID.matches(it) } ?: return@mapNotNull null
        TiktokVideo(id, o.optString("coverUrl").takeIf { it.startsWith("https://") && it.length < 2000 })
    }
    if (entries.length() > 0 && videos.isEmpty()) return null // entries without a usable id: the format changed
    return videos.distinctBy { it.id }.sortedWith(compareByDescending<TiktokVideo> { it.id.length }.thenByDescending { it.id })
}
