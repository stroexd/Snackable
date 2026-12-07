package app.snackable.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.snackable.data.FeedItem
import app.snackable.data.Platform

/** What the pager needs from the player of one page (DESIGN.md 4.7). Everything is asked for, nothing is read back. */
interface FeedPlayer {
    fun play()
    fun pause()
    fun setMuted(muted: Boolean)
}

/**
 * Where a page's player comes from. The real one is [WebPlayerSurface] (one official embed player in a WebView);
 * tests plug in a fake that only records the calls, so "only one plays" is checked without a WebView.
 * [bind] hands the controller to the page (null again when the player is gone); [onReady]/[onError] come from the player.
 */
fun interface PlayerSurface {
    @Composable
    fun Content(item: FeedItem, modifier: Modifier, onReady: () -> Unit, onError: () -> Unit, bind: (FeedPlayer?) -> Unit)
}

/** The referer YouTube wants for embeds: the application id as a domain (docs/vision/youtube.md, Spike 7/8), so the debug build sends its own id. */
internal fun embedBase(packageName: String) = "https://$packageName"

/** A player that has not said "ready" by then shows "Video nicht verfügbar" instead of loading for ever (device test 1). */
internal const val READY_TIMEOUT_MS = 25_000L

private const val STAGE_HEX = "#17110D"

private fun safe(id: String) = id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }

/** Both pages keep what was asked for in `S` and apply it as soon as the player says it is ready, so early calls are not lost. */
private const val SHARED_JS = """
var S={play:false,mute:false,ready:false};
window.snack={set:function(p,m){S.play=p;S.mute=m;apply()}};
"""

/** YouTube: the IFrame API (documented), Shorts loop, no fullscreen button (a WebView has no fullscreen view). Errors 100/101/150/153 arrive as `error:<code>`. */
internal fun youtubePlayerHtml(id: String): String {
    val v = safe(id)
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:$STAGE_HEX}iframe{border:0}</style></head><body><div id="p"></div>
<script>$SHARED_JS
var P=null;
function apply(){if(!S.ready)return;try{if(S.mute)P.mute();else P.unMute();if(S.play)P.playVideo();else P.pauseVideo()}catch(e){}}
</script>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
function onYouTubeIframeAPIReady(){P=new YT.Player('p',{width:'100%',height:'100%',videoId:'$v',
playerVars:{playsinline:1,rel:0,fs:0,loop:1,playlist:'$v'},
events:{onReady:function(){S.ready=true;Snack.event('ready');apply()},onError:function(e){Snack.event('error:'+e.data)}}})}
</script></body></html>"""
}

/**
 * TikTok: `player/v1` (documented) steered by postMessage; it reports onPlayerReady / onPlayerError.
 * Only with `autoplay=1` does it ever send onPlayerReady (measured: with `autoplay=0` nothing comes, device test 1), so it
 * starts muted and the page pauses / unmutes it right at ready, as asked for in `S`.
 */
internal fun tiktokPlayerHtml(id: String): String {
    val v = safe(id)
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:$STAGE_HEX}iframe{border:0;width:100%;height:100%}</style></head><body>
<iframe id="f" src="https://www.tiktok.com/player/v1/$v?controls=1&description=0&music_info=0&rel=0&loop=1&autoplay=1&muted=1" allow="autoplay; fullscreen"></iframe>
<script>$SHARED_JS
var F=document.getElementById('f');
function send(t){F.contentWindow.postMessage({'x-tiktok-player':true,type:t},'*')}
function apply(){if(!S.ready)return;send(S.mute?'mute':'unMute');send(S.play?'play':'pause')}
window.addEventListener('message',function(e){var d=e.data;if(!d||!d['x-tiktok-player'])return;
if(d.type==='onPlayerReady'){S.ready=true;Snack.event('ready');apply()}else if(d.type==='onPlayerError'){Snack.event('error:'+d.value)}});
</script></body></html>"""
}

internal fun playerHtml(item: FeedItem) = if (item.platform == Platform.TIKTOK) tiktokPlayerHtml(item.videoId) else youtubePlayerHtml(item.videoId)

/** Controller of one WebView: remembers what was asked for and sends it to the page (the page keeps it until the player is ready). */
private class WebFeedPlayer(private val web: WebView) : FeedPlayer {
    private var playing = false
    private var muted = false
    override fun play() { playing = true; push() }
    override fun pause() { playing = false; push() }
    override fun setMuted(muted: Boolean) { this.muted = muted; push() }
    fun push() { web.evaluateJavascript("window.snack&&snack.set($playing,$muted)", null) }
}

/** The real player: an official embed (YouTube IFrame API / TikTok player v1) in its own WebView, loaded with the app id as base URL. */
object WebPlayerSurface : PlayerSurface {
    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface") // the embed players are JavaScript; the bridge only takes two event names
    @Composable
    override fun Content(item: FeedItem, modifier: Modifier, onReady: () -> Unit, onError: () -> Unit, bind: (FeedPlayer?) -> Unit) {
        val ready = rememberUpdatedState(onReady)
        val failed = rememberUpdatedState(onError)
        val holder = remember { arrayOfNulls<WebFeedPlayer>(1) }
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                val web = WebView(ctx)
                val player = WebFeedPlayer(web)
                holder[0] = player
                val main = Handler(Looper.getMainLooper())
                var isReady = false
                web.apply {
                    setBackgroundColor(0xFF17110D.toInt())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false // autoplay of the current page, with sound
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    addJavascriptInterface(object {
                        @JavascriptInterface fun event(kind: String) {
                            main.post {
                                if (kind == "ready") { isReady = true; ready.value(); player.push() } else if (kind.startsWith("error")) failed.value()
                            }
                        }
                    }, "Snack")
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true) // the players are iframes of youtube.com / tiktok.com
                    webViewClient = object : WebViewClient() {
                        // The page never navigates away (logo taps etc.); "Im Original öffnen" is the way out. The players'
                        // own frames navigate freely: blocking those stopped them from loading.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) failed.value()
                        }
                    }
                    loadDataWithBaseURL(embedBase(ctx.packageName), playerHtml(item), "text/html", "utf-8", null)
                    val timeout = Runnable { if (!isReady) failed.value() }
                    tag = timeout
                    postDelayed(timeout, READY_TIMEOUT_MS) // removed with the view (onRelease)
                }
            },
            onRelease = { (it.tag as? Runnable)?.let(it::removeCallbacks); it.stopLoading(); it.destroy() },
        )
        SideEffect { holder[0]?.let(bind) }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { bind(null) } }
    }
}
