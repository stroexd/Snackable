package app.snackable.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.Message
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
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
import app.snackable.FeedLog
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
internal const val READY_TIMEOUT_MS = 15_000L

private const val STAGE_HEX = "#17110D"

/** Player iframe over the whole WebView. Not `height:100%`: inside the pager the page's root is 0 px high, so the video was invisible (device test 2). */
private const val FILL = "position:fixed;left:0;top:0;width:100%;height:100%"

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
<style>html,body{margin:0;height:100%;overflow:hidden;background:$STAGE_HEX}iframe{border:0;$FILL}</style></head><body><div id="p"></div>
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
 * The autoplay still starts a neighbour after that pause (measured in Chromium, TEST 8b: it played with sound ~1 s after ready),
 * so a page that is not asked to play stays muted, and the first time it reports playing (`onStateChange` 1, the autoplay) it is
 * paused again. Only once: a later start is the user's own (TalkBack: no autoplay, the player's own play button).
 */
internal fun tiktokPlayerHtml(id: String): String {
    val v = safe(id)
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:$STAGE_HEX}iframe{border:0;$FILL}</style></head><body>
<iframe id="f" src="https://www.tiktok.com/player/v1/$v?controls=1&description=0&music_info=0&rel=0&loop=1&autoplay=1&muted=1" allow="autoplay; fullscreen"></iframe>
<script>$SHARED_JS
var F=document.getElementById('f'),held=false;
function send(t){F.contentWindow.postMessage({'x-tiktok-player':true,type:t},'*')}
function apply(){if(!S.ready)return;send(S.play&&!S.mute?'unMute':'mute');send(S.play?'play':'pause')}
window.addEventListener('message',function(e){var d=e.data;if(!d||!d['x-tiktok-player'])return;
if(d.type==='onPlayerReady'){S.ready=true;Snack.event('ready');apply()}else if(d.type==='onStateChange'&&d.value===1&&!S.play&&!held){held=true;send('pause')}else if(d.type==='onPlayerError'){Snack.event('error:'+JSON.stringify(d.value))}});
</script></body></html>"""
}

/**
 * Instagram: the official reel embed as an iframe (no autoplay, one tap plays with sound, no control API; measured, Entscheidung Feed 6.3).
 * Ready = first postMessage `LOADING`/`MEASURE` from instagram.com, or the iframe's load event, whichever comes first.
 * Pause = reload: when `set(false, …)` follows a `set(true, …)` the iframe is loaded again, so no sound runs on. A page that was
 * never current is not reloaded. Muting has no effect. Links in the embed are `target=_blank` (opened outside, see [externalTarget]).
 */
internal fun instagramPlayerHtml(code: String): String {
    val v = safe(code)
    return """<!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:$STAGE_HEX}#c{position:absolute;left:0;top:0;transform-origin:top left}iframe{border:0;display:block;width:100%;height:100%}</style></head><body>
<div id="c"><iframe id="f" src="https://www.instagram.com/reel/$v/embed/" allow="autoplay; encrypted-media; fullscreen"></iframe></div>
<script>$SHARED_JS
var F=document.getElementById('f'),C=document.getElementById('c'),cur=false,H=0;
/* The white embed card sits whole (no crop) and centred on the dark stage: width 326..540, height from MEASURE, scaled down to fit. */
function layout(){var W=innerWidth,B=innerHeight,w=Math.min(540,Math.max(326,W)),h=H||B,s=Math.min(1,W/w,B/h);
C.style.width=w+'px';C.style.height=h+'px';C.style.transform='scale('+s+')';
C.style.left=((W-w*s)/2)+'px';C.style.top=((B-h*s)/2)+'px'}
layout();addEventListener('resize',layout);
function ready(){if(!S.ready){S.ready=true;Snack.event('ready')}}
function apply(){if(S.play){cur=true}else if(cur){cur=false;F.setAttribute('src',F.getAttribute('src'))}}
F.addEventListener('load',ready);
window.addEventListener('message',function(e){if(e.origin!=='https://www.instagram.com')return;var d=e.data;
if(typeof d==='string'){try{d=JSON.parse(d)}catch(x){return}}
if(!d)return;
if(d.type==='MEASURE'){var m=d.details&&d.details.height||d.height;if(m>0){H=m;layout()}ready()}else if(d.type==='LOADING')ready()});
</script></body></html>"""
}

internal fun playerHtml(item: FeedItem) = when (item.platform) {
    Platform.TIKTOK -> tiktokPlayerHtml(item.videoId)
    Platform.INSTAGRAM -> instagramPlayerHtml(item.videoId)
    else -> youtubePlayerHtml(item.videoId)
}

private val EXTERNAL_HOSTS = listOf("youtube.com", "youtu.be", "tiktok.com", "instagram.com", "instagr.am")

/** The URL if the page may open it outside the app (http(s) on YouTube, TikTok or Instagram), else null: everything else stays blocked. */
internal fun externalTarget(url: String?): Uri? {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
    if (uri.scheme != "https" && uri.scheme != "http") return null
    val host = uri.host?.lowercase() ?: return null
    return uri.takeIf { EXTERNAL_HOSTS.any { host == it || host.endsWith(".$it") } }
}

/** Opens [url] outside the app if it is allowed ([externalTarget]); true if it was (the caller then drops the navigation either way). */
private fun openOutside(ctx: Context, url: String?): Boolean {
    val uri = externalTarget(url) ?: return false
    FeedLog.add("extern öffnen ${uri.host}")
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    return true
}

/** Controller of one WebView: remembers what was asked for and sends it to the page (the page keeps it until the player is ready). */
private class WebFeedPlayer(private val web: WebView) : FeedPlayer {
    private var playing = false
    private var muted = false
    override fun play() { playing = true; push() }
    override fun pause() { playing = false; push() }
    override fun setMuted(muted: Boolean) { this.muted = muted; push() }
    fun push() { web.evaluateJavascript("window.snack&&snack.set($playing,$muted)", null) }
}

/** The real player: an official embed (YouTube IFrame API / TikTok player v1 / Instagram reel embed) in its own WebView, loaded with the app id as base URL. */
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
                val start = SystemClock.elapsedRealtime()
                val label = "${item.platform.label} ${item.videoId}"
                fun since() = "${SystemClock.elapsedRealtime() - start} ms"
                var isReady = false
                FeedLog.add("$label laden")
                web.apply {
                    setBackgroundColor(0xFF17110D.toInt())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false // autoplay of the current page, with sound
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.setSupportMultipleWindows(true) // target=_blank of the embeds arrives in onCreateWindow
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    addJavascriptInterface(object {
                        @JavascriptInterface fun event(kind: String) {
                            main.post {
                                if (kind == "ready") {
                                    if (!isReady) FeedLog.add("$label ready ${since()}")
                                    isReady = true; ready.value(); player.push()
                                } else if (kind.startsWith("error")) { FeedLog.add("$label Fehler ${kind.removePrefix("error:")} ${since()}"); failed.value() }
                            }
                        }
                    }, "Snack")
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true) // the players are iframes of youtube.com / tiktok.com
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                            if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) FeedLog.add("$label JS-Fehler ${m.message().take(160)}")
                            return true
                        }
                        // Links with target=_blank: the original opens outside, nothing else is shown (a throw-away WebView only learns the URL).
                        override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                            val sink = WebView(view.context)
                            sink.webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean { openOutside(view.context, r.url.toString()); main.post { v.destroy() }; return true }
                                override fun onPageStarted(v: WebView, url: String?, favicon: android.graphics.Bitmap?) { openOutside(view.context, url); v.stopLoading(); main.post { v.destroy() } }
                            }
                            (resultMsg.obj as WebView.WebViewTransport).webView = sink
                            resultMsg.sendToTarget()
                            return true
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        // The page never shows another page: navigations of the main frame (logo, "Watch on TikTok") open the original
                        // outside if it is YouTube, TikTok or Instagram, else they are dropped. The players' own frames navigate freely:
                        // blocking those stopped them from loading.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            if (!request.isForMainFrame) return false
                            openOutside(view.context, request.url.toString())
                            return true
                        }
                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) { FeedLog.add("$label Ladefehler ${error.errorCode} ${since()}"); failed.value() }
                        }
                    }
                    loadDataWithBaseURL(embedBase(ctx.packageName), playerHtml(item), "text/html", "utf-8", null)
                    val timeout = Runnable { if (!isReady) { FeedLog.add("$label Timeout ${since()}"); failed.value() } }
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
