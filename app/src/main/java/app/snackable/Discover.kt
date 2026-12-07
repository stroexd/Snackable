package app.snackable

import java.net.URLEncoder
import java.util.Locale

/** The three search pages of "Entdecken" (docs/vision/entscheidungen.md §1.3). */
enum class SearchTarget { YOUTUBE, TIKTOK, INSTAGRAM }

/** Instagram hashtag from a search term: lower case, letters (umlauts, ß), digits and "_" only, no whitespace. */
fun instagramTag(term: String): String = term.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() || it == '_' }

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

/** Search URL for [term] (trimmed, URL-encoded); null when there is nothing to search for (blank, or no Instagram tag left). */
fun searchUrl(target: SearchTarget, term: String): String? {
    val q = term.trim()
    if (q.isEmpty() || instagramTag(q).isEmpty()) return null
    return when (target) {
        SearchTarget.YOUTUBE -> "https://m.youtube.com/results?search_query=${enc(q)}+shorts"
        SearchTarget.TIKTOK -> "https://www.tiktok.com/search?q=${enc(q)}"
        SearchTarget.INSTAGRAM -> "https://www.instagram.com/explore/tags/${enc(instagramTag(q))}/"
    }
}
