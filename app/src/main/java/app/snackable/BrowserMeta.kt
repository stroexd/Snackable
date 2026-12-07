package app.snackable

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import app.snackable.data.Source
import app.snackable.extract.instagramOpenUrl
import app.snackable.extract.instagramSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

private const val READ_TAGS = """(function(){function g(p){var m=document.querySelector('meta[property="'+p+'"]');return m?m.content:''}
return JSON.stringify({d:g('og:description'),i:g('og:image')})})()"""

/**
 * Instagram hands a post's caption only to real browsers, not to plain HTTP requests. So the post is loaded once in an
 * invisible WebView, logged out, like any visitor's browser would, and its preview tags (og:description/og:image) are
 * read. No login, no cookies kept. Null if nothing came within [timeoutMs].
 */
@SuppressLint("SetJavaScriptEnabled") // Instagram renders the post with JavaScript; we only read two meta tags
suspend fun browserMeta(context: Context, url: String, timeoutMs: Long = 15_000): Pair<String, String>? = withContext(Dispatchers.Main) {
    val web = WebView(context.applicationContext)
    val handler = Handler(Looper.getMainLooper())
    try {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                val poll = object : Runnable {
                    override fun run() = web.evaluateJavascript(READ_TAGS) { raw ->
                        val o = runCatching { JSONObject(JSONTokener(raw).nextValue() as String) }.getOrNull()
                        val desc = o?.optString("d").orEmpty()
                        if (desc.isNotBlank()) { if (cont.isActive) cont.resume(desc to o!!.optString("i")) }
                        else handler.postDelayed(this, 500)
                    }
                }
                web.settings.javaScriptEnabled = true
                web.settings.domStorageEnabled = true
                web.settings.blockNetworkImage = true // only the text is needed
                web.webViewClient = WebViewClient() // stay inside the WebView, never hand off to the Instagram app
                web.loadUrl(url)
                // Instagram's page keeps loading in the background, so "page finished" may never come: just look every half second.
                handler.postDelayed(poll, 500)
            }
        }
    } finally {
        handler.removeCallbacksAndMessages(null)
        web.stopLoading()
        web.clearCache(true)
        web.destroy()
        // Leave nothing of the visit behind: no cookies, no site storage.
        CookieManager.getInstance().run { removeAllCookies(null); flush() }
        WebStorage.getInstance().deleteAllData()
    }
}

/** Instagram: plain requests only get the login wall; a real (invisible) browser still gets the caption. */
suspend fun instagramViaBrowser(context: Context, url: String): Source? = try {
    browserMeta(context, instagramOpenUrl(url))?.let { instagramSource(it.first, it.second, url) }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null // no WebView on this device, or still no caption: the manual way stays
}
