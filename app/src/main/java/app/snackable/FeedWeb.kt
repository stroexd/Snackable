package app.snackable

import app.snackable.ui.embedBase
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import app.snackable.extract.http
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import java.io.IOException

/** Is there a validated network with internet? (A failed request while this says no is "offline", not a broken source.) */
fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
    // Validated (DESIGN 4.7): behind a captive portal the requests would fail and rest TikTok and the channels for 24 h.
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

/** Page for the invisible player: the IFrame API with the playlist `list` (Entscheidung §1); the ids go back through [Bridge]. */
internal fun playlistHtml(playlist: String): String {
    val list = playlist.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
    return """<!DOCTYPE html><html><body><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var L='$list';
function poll(p,n){var a=p.getPlaylist();if(a&&a.length)Snackable.ids(L,JSON.stringify(a));else if(n<20)setTimeout(function(){poll(p,n+1)},250);else Snackable.fail(L,-2)}
function onYouTubeIframeAPIReady(){try{new YT.Player('p',{width:'200',height:'200',playerVars:{listType:'playlist',list:L},
events:{onReady:function(e){poll(e.target,0)},onError:function(e){Snackable.fail(L,e.data)}}})}catch(x){Snackable.fail(L,-1)}}
</script></body></html>"""
}

/**
 * YouTube without a key: one invisible WebView (application context, main thread, reused for all channels) loads the
 * official IFrame player with `listType=playlist`, and `getPlaylist()` gives the ids. Errors 100/101/150 (no such playlist,
 * no embedding) and the [timeoutMs] end the attempt with an exception. [release] destroys the WebView.
 */
@SuppressLint("SetJavaScriptEnabled") // the IFrame API is JavaScript; only the id list is read back
class WebViewYoutubePlaylistSource(private val app: Application, private val timeoutMs: Long = 10_000) : YoutubePlaylistSource {
    private val mutex = Mutex()
    private var web: WebView? = null // main thread only
    @Volatile private var current: Pair<String, CompletableDeferred<List<String>>>? = null

    private inner class Bridge {
        @JavascriptInterface fun ids(list: String, json: String) {
            val (want, done) = current ?: return
            if (list != want) return
            runCatching { JSONArray(json).let { a -> (0 until a.length()).map { a.getString(it) } } }
                .onSuccess { done.complete(it) }.onFailure { done.completeExceptionally(it) }
        }
        @JavascriptInterface fun fail(list: String, code: Int) {
            val (want, done) = current ?: return
            if (list == want) done.completeExceptionally(IOException("YouTube-Player Fehler $code"))
        }
    }

    override suspend fun playlist(playlist: String): List<String> = mutex.withLock {
        withContext(Dispatchers.Main) {
            val done = CompletableDeferred<List<String>>()
            val w = web ?: WebView(app).also {
                it.settings.javaScriptEnabled = true
                it.settings.domStorageEnabled = true
                it.settings.blockNetworkImage = true
                it.webViewClient = WebViewClient()
                it.addJavascriptInterface(Bridge(), "Snackable")
                web = it
            }
            current = playlist.filter { c -> c.isLetterOrDigit() || c == '-' || c == '_' } to done
            try {
                w.loadDataWithBaseURL(embedBase(app.packageName), playlistHtml(playlist), "text/html", "utf-8", null)
                withTimeoutOrNull(timeoutMs) { done.await() } ?: throw IOException("YouTube-Player: keine Antwort in $timeoutMs ms")
            } finally {
                current = null
                w.loadUrl("about:blank")
            }
        }
    }

    override fun release() {
        // destroy() must run on the main thread; post it so release() may be called from anywhere
        android.os.Handler(android.os.Looper.getMainLooper()).post { web?.destroy(); web = null }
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
