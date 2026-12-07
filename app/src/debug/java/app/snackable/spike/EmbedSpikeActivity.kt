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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.snackable.FeedLog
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
 * Spike, DEBUG BUILD ONLY (src/debug). The Snack-Feed replaced the YouTube and TikTok parts (Entscheidung Snack-Feed §3); what is
 * left is Instagram: the oEmbed of one reel ("Reel") and the profile embed `https://www.instagram.com/<user>/embed/` ("Profil"),
 * the open measuring point: does the profile embed play reels inline on a private IP, without a login? (Entscheidung §1)
 */

private const val REFERER = "https://www.instagram.com"
private const val REEL = "https://www.instagram.com/p/CUbHfhpswxt/" // public post, oEmbed answers without a token
private const val PROFILE = "chefkoch"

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

private val VIEWS = listOf("Reel", "Profil", "Feed-Log")

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Spike() {
    var view by remember { mutableIntStateOf(0) }
    val inputs = remember { mutableStateListOf(REEL, PROFILE) }
    var state by remember { mutableStateOf("–") }
    var error by remember { mutableStateOf("–") }
    var web by remember { mutableStateOf<WebView?>(null) }
    val log = remember { mutableStateListOf<String>() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val time = remember { SimpleDateFormat("HH:mm:ss", Locale.GERMANY) }

    fun note(text: String) { log.add(0, "${time.format(Date())} $text"); while (log.size > 10) log.removeAt(log.lastIndex) }

    fun load() {
        state = "–"; error = "–"
        val w = web ?: return
        if (view == 0) {
            note("oEmbed anfragen")
            thread {
                val result = runCatching { instagramOembed(inputs[0].trim()) }
                Handler(Looper.getMainLooper()).post {
                    result.onSuccess { html ->
                        w.loadDataWithBaseURL(REFERER, "<html><body style=\"margin:0\">$html</body></html>", "text/html", "utf-8", null)
                        state = "oEmbed geladen"; note("oEmbed geladen")
                    }.onFailure { error = it.message.orEmpty(); state = "oEmbed fehlgeschlagen"; note("oEmbed: ${it.message}") }
                }
            }
        } else {
            val user = inputs[1].trim().trimStart('@').filter { it.isLetterOrDigit() || it == '.' || it == '_' }
            if (user.isEmpty()) { note("kein Profil-Handle"); return }
            // The profile embed as a page of its own (a tap inside it is what the spike observes: reel inline, or /accounts/login?).
            w.loadUrl("$REFERER/$user/embed/")
            state = "Profil-Embed geladen"; note("Profil /$user/embed/ laden")
        }
    }

    val mono = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
    val status = "Zustand: $state · Fehler: $error · Referer: $REFERER"

    @Composable fun player(modifier: Modifier) = AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                addJavascriptInterface(Bridge { kind, data -> note("$kind $data".trim()) }, "Spike")
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(m: ConsoleMessage): Boolean { note("js: ${m.message().take(120)}"); return true }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(v: WebView, url: String) { note("fertig ${url.take(80)}") }
                    override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) {
                        if (r.isForMainFrame) { error = "${e.errorCode} ${e.description}"; note("Ladefehler $error") }
                    }
                    override fun onReceivedHttpError(v: WebView, r: WebResourceRequest, e: WebResourceResponse) {
                        note("HTTP ${e.statusCode} ${r.url.host}${r.url.path.orEmpty().take(40)}")
                    }
                }
                web = this
            }
        },
        onRelease = { it.destroy(); if (web === it) web = null },
    )

    @Composable fun tabs() = SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        VIEWS.forEachIndexed { i, name ->
            SegmentedButton(
                selected = view == i, onClick = { if (view != i) { view = i; state = "–"; error = "–"; log.clear() } },
                shape = SegmentedButtonDefaults.itemShape(i, VIEWS.size),
            ) { Text(name) }
        }
    }

    @Composable fun controls(modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        tabs()
        OutlinedTextField(
            value = inputs[view], onValueChange = { inputs[view] = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (view == 0) "Reel- oder Post-Link" else "Profil-Handle") }, singleLine = true, shape = Pill, colors = snackFieldColors(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            FilledTonalButton(onClick = ::load, modifier = Modifier.heightIn(min = 40.dp)) { Text("Laden") }
        }
        Text(status, style = mono)
        log.forEach { Text(it, style = mono.copy(fontSize = 13.sp)) }
        TextButton(onClick = {
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Embed-Spike", (listOf(status) + log).joinToString("\n")))) }
        }) { Text("Log kopieren") }
    }

    Scaffold(contentWindowInsets = SafeBars, topBar = { TopAppBar(title = { Text("Embed-Spike") }) }) { padding ->
        val scroll = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Spacing.md)
        // One live WebView at a time: a new view gets a fresh one (key), the old one is destroyed in onRelease.
        androidx.compose.runtime.key(view) {
            if (view == 2) {
                // The tabs stay on top, so "Reel" and "Profil" can be reached again from the Feed-Log (TEST 8b).
                Column(scroll, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) { tabs(); FeedLogView(Modifier.fillMaxWidth()) }
            } else if (isShortScreen()) {
                Row(scroll, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    player(Modifier.heightIn(max = screenHeight() * 0.6f).aspectRatio(9f / 16f))
                    controls(Modifier.weight(1f))
                }
            } else {
                Column(scroll, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    player(Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(max = screenHeight() * 0.6f).aspectRatio(9f / 16f))
                    controls(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** Tab "Feed-Log": the lines of [FeedLog] (sources, players, JS errors of the real feed), newest at the bottom, copyable. */
@Composable
private fun FeedLogView(modifier: Modifier) {
    var lines by remember { mutableStateOf(FeedLog.lines()) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val mono = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            FilledTonalButton(onClick = { lines = FeedLog.lines() }, modifier = Modifier.heightIn(min = 40.dp)) { Text("Aktualisieren") }
            TextButton(onClick = {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Feed-Log", FeedLog.lines().joinToString("\n")))) }
            }) { Text("Log kopieren") }
        }
        Text("${lines.size} Zeilen", style = mono)
        lines.forEach { Text(it, style = mono) }
    }
}
