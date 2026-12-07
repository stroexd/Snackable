package app.snackable.extract

import app.snackable.data.Platform
import java.net.URI

private val URL_RE = Regex("""https?://[^\s<>"'„“”]+""")

/** First http(s) URL in shared text ("Schau mal https://vm.tiktok.com/xyz lecker"), without trailing punctuation. */
fun firstUrl(text: String): String? = URL_RE.find(text)?.value?.trimEnd('.', ',', '!', '?', ')', ';', ':')

private val YT_ID = Regex("""[A-Za-z0-9_-]{6,}""")

fun youtubeId(url: String): String? {
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val host = uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
    val segs = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
    val id = when {
        host == "youtu.be" -> segs.firstOrNull()
        host == "youtube.com" && segs.firstOrNull() in setOf("shorts", "live", "embed") -> segs.getOrNull(1)
        host == "youtube.com" && segs.firstOrNull() == "watch" ->
            uri.rawQuery?.split('&')?.firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
        else -> null
    }
    return id?.takeIf { YT_ID.matches(it) }
}

private val IG_KINDS = setOf("reel", "reels", "p")

fun detectPlatform(url: String): Platform? {
    if (youtubeId(url) != null) return Platform.YOUTUBE
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    val segs = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
    return when {
        host == "vm.tiktok.com" || host == "vt.tiktok.com" -> Platform.TIKTOK.takeIf { segs.isNotEmpty() }
        host.endsWith("tiktok.com") -> Platform.TIKTOK.takeIf { segs.size >= 3 && segs[1] == "video" || segs.firstOrNull() == "t" }
        host.endsWith("instagram.com") -> Platform.INSTAGRAM.takeIf { segs.size >= 2 && segs[0] in IG_KINDS || segs.size >= 3 && segs[1] in IG_KINDS }
        else -> null
    }
}

private val IG_POST = Regex("""^https?://(?:www\.)?instagram\.com/(?:[\w.]+/)?(?:p|reels?)/([\w-]+)""", RegexOption.IGNORE_CASE)

/**
 * Link for "Original öffnen" (every platform; only Instagram links change). The Instagram app opens `/p/…` links only as an entry in the home feed, `/reel/…` as the
 * post itself with its caption (also for photo posts). Tracking parameters are dropped.
 */
fun instagramOpenUrl(url: String): String = IG_POST.find(url.trim())?.let { "https://www.instagram.com/reel/${it.groupValues[1]}/" } ?: url

/**
 * Canonical video id from any supported link form, or null: "youtube:<id>", "tiktok:<numeric id>", "instagram:<shortcode>"
 * (`/p/`, `/reel/` and `/reels/` of one shortcode are the same video). Pure, no network: TikTok short links
 * (`vm.`/`vt.`/`/t/`) carry no id until their redirect is resolved, see [resolveVideoKey].
 */
fun canonicalVideoKey(url: String): String? {
    youtubeId(url)?.let { return "youtube:$it" }
    val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    val segs = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
    return when {
        host == "tiktok.com" || host.endsWith(".tiktok.com") ->
            segs.getOrNull(2)?.takeIf { segs[1] == "video" && it.all(Char::isDigit) }?.let { "tiktok:$it" }
        host == "instagram.com" || host.endsWith(".instagram.com") ->
            (if (segs.getOrNull(0) in IG_KINDS) segs.getOrNull(1) else if (segs.getOrNull(1) in IG_KINDS) segs.getOrNull(2) else null)
                ?.takeIf { Regex("""[\w-]+""").matches(it) }?.let { "instagram:$it" }
        else -> null
    }
}
