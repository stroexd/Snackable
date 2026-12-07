package app.snackable.spike

import android.annotation.SuppressLint
import android.content.ClipData
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.snackable.extract.youtubeId
import app.snackable.ui.SafeBars
import app.snackable.ui.isShortScreen
import app.snackable.ui.screenHeight
import app.snackable.ui.snackFieldColors
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.SnackableTheme
import app.snackable.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

/*
 * Sprint 7 spike, DEBUG BUILD ONLY (src/debug): one WebView per platform, as the S8 feed would use them.
 * It answers on a real device: does the YouTube embed play with a set Referer (error 153 otherwise)? Does TikTok's player/v1
 * take postMessage commands and does a per-domain limit hit an app WebView? How does the Instagram oEmbed behave?
 * Example links are fixed (public videos, checked 07.12.2026 via their oEmbed endpoints) but editable in the text field.
 */

/** YouTube: "the domain name must be your application identifier" (docs/vision/youtube.md). The release id, not the debug suffix: this is what S8 will send. */
private const val REFERER = "https://app.snackable"

private val PLATFORMS = listOf("YouTube", "TikTok", "Instagram")
private val EXAMPLES = listOf(
    "https://www.youtube.com/shorts/18bBn7IeW30", // leilakocht, "Turkish Eggs"
    "https://www.tiktok.com/@scout2015/video/6718335390845095173", // TikTok's own embed-docs example (not a cooking video; swap in a recipe link)
    "https://www.instagram.com/p/CUbHfhpswxt/", // public post, oEmbed answers without a token
)

class EmbedSpikeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { SnackableTheme { Spike() } }
    }
}

/** Events from the pages' JavaScript arrive on a WebView thread; everything is handed to the main thread. */
private class Bridge(private val onEvent: (String, String) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    @JavascriptInterface fun event(kind: String, data: String) { main.post { onEvent(kind, data) } }
}

private val YT_STATES = mapOf("-1" to "unstarted", "0" to "ended", "1" to "playing", "2" to "paused", "3" to "buffering", "5" to "cued")

private fun youtubePage(id: String) = """
<html><body style="margin:0;background:#000"><div id="p"></div>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady() {
  player = new YT.Player('p', {width: '100%', height: '100%', videoId: '$id', playerVars: {playsinline: 1, rel: 0},
    events: {onReady: function () { Spike.event('onReady', ''); },
             onStateChange: function (e) { Spike.event('onStateChange', String(e.data)); },
             onError: function (e) { Spike.event('onError', String(e.data)); }}});
}
</script></body></html>"""

private fun tiktokPage(id: String) = """
<html><body style="margin:0;background:#000">
<iframe id="f" src="https://www.tiktok.com/player/v1/$id?controls=1&description=0&music_info=0&rel=0&loop=0&autoplay=0"
  allow="autoplay; fullscreen" style="border:0;width:100%;height:100vh"></iframe>
<script>
window.addEventListener('message', function (e) {
  var d = e.data;
  if (d && d['x-tiktok-player']) Spike.event(d.type, d.value === undefined ? '' : JSON.stringify(d.value));
});
function cmd(t) { document.getElementById('f').contentWindow.postMessage({type: t, 'x-tiktok-player': true}, '*'); }
</script></body></html>"""

private fun parseTiktokId(s: String) = Regex("""(\d{8,})""").find(s)?.value

/** Instagram oEmbed without a token (Meta, 15.06.2026): the JSON's "html" is the embed. Returns html or throws with the HTTP error. */
private fun instagramOembed(link: String): String {
    val url = URL("https://graph.facebook.com/v23.0/instagram_oembed?url=" + URLEncoder.encode(link, "UTF-8"))
    val c = url.openConnection() as HttpURLConnection
    c.connectTimeout = 10_000; c.readTimeout = 10_000
    val code = c.responseCode
    val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    if (code !in 200..299) throw IllegalStateException("HTTP $code ${body.take(160)}")
    return org.json.JSONObject(body).getString("html")
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Spike() {
    var tab by remember { mutableIntStateOf(0) }
    val inputs = remember { mutableStateListOf(*EXAMPLES.toTypedArray()) }
    var state by remember { mutableStateOf("–") }
    var error by remember { mutableStateOf("–") }
    var muted by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    val log = remember { mutableStateListOf<String>() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val time = remember { SimpleDateFormat("HH:mm:ss", Locale.GERMANY) }

    fun note(text: String) { log.add(0, "${time.format(Date())} $text"); while (log.size > 10) log.removeAt(log.lastIndex) }
    val onEvent: (String, String) -> Unit = remember {
        { kind, data ->
            note("$kind $data".trim())
            when (kind) {
                "onStateChange" -> state = if (data in YT_STATES) YT_STATES.getValue(data) else data
                "onError", "onPlayerError" -> error = data.ifEmpty { kind }
                "onPlayerReady", "onReady" -> state = "ready"
            }
        }
    }

    fun js(code: String) { web?.evaluateJavascript(code, null) }
    fun load() {
        state = "–"; error = "–"; muted = false
        val w = web ?: return
        val src = inputs[tab]
        when (tab) {
            0 -> youtubeId(src)?.let { w.loadDataWithBaseURL(REFERER, youtubePage(it), "text/html", "utf-8", null); note("YouTube $it laden") }
                ?: (if (Regex("[A-Za-z0-9_-]{6,}").matches(src.trim())) src.trim() else null)?.let {
                    w.loadDataWithBaseURL(REFERER, youtubePage(it), "text/html", "utf-8", null); note("YouTube $it laden")
                } ?: note("keine YouTube-ID")
            1 -> parseTiktokId(src)?.let { w.loadDataWithBaseURL(REFERER, tiktokPage(it), "text/html", "utf-8", null); note("TikTok $it laden") }
                ?: note("keine TikTok-ID")
            else -> {
                note("oEmbed anfragen")
                thread {
                    val result = runCatching { instagramOembed(src.trim()) }
                    Handler(Looper.getMainLooper()).post {
                        result.onSuccess { html ->
                            w.loadDataWithBaseURL("https://www.instagram.com", "<html><body style=\"margin:0\">$html</body></html>", "text/html", "utf-8", null)
                            state = "oEmbed geladen"; note("oEmbed geladen")
                        }.onFailure { error = it.message.orEmpty(); state = "oEmbed fehlgeschlagen"; note("oEmbed: ${it.message}") }
                    }
                }
            }
        }
    }
    fun play() = if (tab == 0) js("player.playVideo()") else js("cmd('play')")
    fun pause() = if (tab == 0) js("player.pauseVideo()") else js("cmd('pause')")
    fun mute() {
        muted = !muted
        if (tab == 0) js(if (muted) "player.mute()" else "player.unMute()") else js(if (muted) "cmd('mute')" else "cmd('unMute')")
        note(if (muted) "stumm" else "Ton an")
    }

    val mono = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val status = "Zustand: $state · Fehler: $error · Referer: ${if (tab == 2) "https://www.instagram.com" else REFERER}"

    @Composable fun player(modifier: Modifier) = AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                addJavascriptInterface(Bridge(onEvent), "Spike")
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(m: ConsoleMessage): Boolean { note("js: ${m.message().take(120)}"); return true }
                }
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                        if (r.isForMainFrame) { error = "${e.errorCode} ${e.description}"; note("Ladefehler $error") }
                    }
                    override fun onReceivedHttpError(v: WebView, r: WebResourceRequest, e: WebResourceResponse) {
                        note("HTTP ${e.statusCode} ${r.url.host}")
                    }
                }
                web = this
            }
        },
        onRelease = { it.destroy(); if (web === it) web = null },
    )

    @Composable fun controls(modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        OutlinedTextField(
            value = inputs[tab], onValueChange = { inputs[tab] = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Video-ID oder Link") }, singleLine = true, shape = Pill, colors = snackFieldColors(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            FilledTonalButton(onClick = ::load, modifier = Modifier.heightIn(min = 40.dp)) { Text("Laden") }
            if (tab != 2) {
                FilledTonalButton(onClick = ::play, modifier = Modifier.heightIn(min = 40.dp)) { Text("Play") }
                FilledTonalButton(onClick = ::pause, modifier = Modifier.heightIn(min = 40.dp)) { Text("Pause") }
                FilledTonalButton(onClick = ::mute, modifier = Modifier.heightIn(min = 40.dp)) { Text(if (muted) "Ton" else "Stumm") }
            }
        }
        Text(status, style = mono)
        log.forEach { Text(it, style = mono.copy(fontSize = 13.sp)) }
        TextButton(onClick = {
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Embed-Spike", (listOf(status) + log).joinToString("\n")))) }
        }) { Text("Log kopieren") }
    }

    Scaffold(
        contentWindowInsets = SafeBars,
        topBar = {
            Column {
                TopAppBar(title = { Text("Embed-Spike") })
                PrimaryTabRow(selectedTabIndex = tab) {
                    PLATFORMS.forEachIndexed { i, name ->
                        Tab(selected = tab == i, onClick = { if (tab != i) { tab = i; state = "–"; error = "–"; muted = false; log.clear() } }, text = { Text(name) })
                    }
                }
            }
        },
    ) { padding ->
        val scroll = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Spacing.md)
        // One live WebView at a time: a new tab gets a fresh one (key), the old one is destroyed in onRelease.
        androidx.compose.runtime.key(tab) {
            if (isShortScreen()) {
                Row(scroll, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    player(Modifier.heightIn(max = screenHeight() * 0.6f).aspectRatio(9f / 16f))
                    controls(Modifier.weight(1f))
                }
            } else {
                Column(scroll, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    // 9:16, as wide as the content but at most 60 % of the screen's height.
                    player(Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(max = screenHeight() * 0.6f).aspectRatio(9f / 16f))
                    controls(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
