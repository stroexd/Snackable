package app.snackable

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import app.snackable.extract.http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Is there a validated network with internet? (A failed request while this says no is "offline", not a broken source.) */
fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
    // Validated (DESIGN 4.7): behind a captive portal the requests would fail and rest TikTok and the channels for 24 h.
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

private val YT_VIDEO_ID = Regex("""<yt:videoId>\s*([A-Za-z0-9_-]{11})\s*</yt:videoId>""")

/** The Atom feed of a YouTube playlist → its video ids (`<yt:videoId>`, 11 characters), newest first, nothing else (titles and descriptions are never read). */
internal fun parseYoutubeFeedIds(xml: String): List<String> = YT_VIDEO_ID.findAll(xml).map { it.groupValues[1] }.distinct().toList()

/**
 * YouTube without a key and without a player (Entscheidung §6.4 Nr. 1): the public feed
 * `youtube.com/feeds/videos.xml?playlist_id=UUSH…` over plain HTTP with Snackable's own user agent; [FeedSources] knows the limits.
 */
class RssYoutubePlaylistSource(version: String) : YoutubePlaylistSource {
    private val headers = mapOf(
        "User-Agent" to "Snackable/$version (Android)",
        "Accept" to "application/atom+xml, application/xml;q=0.9",
        "Accept-Language" to "de-DE,de;q=0.9,en;q=0.8",
    )

    override suspend fun playlist(playlist: String): List<String> = withContext(Dispatchers.IO) {
        val list = playlist.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        parseYoutubeFeedIds(http("https://www.youtube.com/feeds/videos.xml?playlist_id=$list", headers, readTimeoutMs = 10_000).body)
    }
}

/** The creator embed over plain HTTP with Snackable's own user agent; a request is made by [FeedSources], which knows the limits. */
class HttpTiktokEmbedSource(version: String) : TiktokEmbedSource {
    private val headers = mapOf(
        "User-Agent" to "Snackable/$version (Android)",
        "Accept" to "text/html",
        "Accept-Language" to "de-DE,de;q=0.9,en;q=0.8",
    )

    override suspend fun embedHtml(handle: String): String = withContext(Dispatchers.IO) { http("https://www.tiktok.com/embed/@$handle", headers).body }
}
