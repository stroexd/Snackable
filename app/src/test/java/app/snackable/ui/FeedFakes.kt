package app.snackable.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import app.snackable.FeedState
import app.snackable.QuickSaveResult
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.Recipe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// Fakes for the Snack-Feed tests: no WebView, no network. The surface records what the pager asks of each player.

fun yt(id: String, name: String = "Anna") = FeedItem(Platform.YOUTUBE, id, "https://www.youtube.com/shorts/$id", name, "UC$id")
fun tt(id: String, name: String = "Ben", handle: String = "ben") =
    FeedItem(Platform.TIKTOK, id, "https://www.tiktok.com/@$handle/video/$id", name, "@$handle")

fun ig(code: String, name: String = "Chefkoch", handle: String = "@chefkoch") =
    FeedItem(Platform.INSTAGRAM, code, "https://www.instagram.com/reel/$code/", name, handle)

/** A poster source without network: hands out a small bitmap for every URL and records what was asked. */
class FakePosters(private val answer: Boolean = true) : PosterSource {
    val requests = mutableListOf<String>()
    override suspend fun load(url: String, widthPx: Int): androidx.compose.ui.graphics.ImageBitmap? {
        requests += url
        return if (answer) androidx.compose.ui.graphics.ImageBitmap(9, 16) else null
    }
}

/** The library entry a quick save of [item] leaves behind (what the button reads its state from). */
fun savedAs(item: FeedItem) = Recipe(
    id = item.videoId.hashCode().toLong(), title = "${item.platform.label}-Video", servings = null, totalMinutes = null, ingredients = emptyList(),
    steps = emptyList(), tags = emptyList(), sourceUrl = item.url, platform = item.platform, thumbnailUrl = null, rawText = "",
    videoKey = item.key, pending = true,
)

class FakeFeed(initial: FeedState, private val onSaved: (FeedItem) -> Unit = {}) : FeedPort {
    val state = MutableStateFlow(initial)
    override val items: StateFlow<FeedState> get() = state
    var retries = 0
    val seen = mutableListOf<String>()
    val saved = mutableSetOf<String>()
    var nextResult: QuickSaveResult? = null
    override fun retry() { retries++ }
    override fun markSeen(videoId: String) { seen += videoId }
    var backgrounds = 0
    override fun background() { backgrounds++ }
    override fun saveFromFeed(item: FeedItem): QuickSaveResult {
        nextResult?.let { return it }
        return if (saved.add(item.videoId)) { onSaved(item); QuickSaveResult.SAVED } else QuickSaveResult.ALREADY_SAVED
    }
}

class FakePlayer(val id: String) : FeedPlayer {
    var playing = false
    var silent = false
    val calls = mutableListOf<String>()
    override fun play() { playing = true; calls += "play" }
    override fun pause() { playing = false; calls += "pause" }
    override fun setMuted(muted: Boolean) { silent = muted; calls += "mute=$muted" }
}

/** A stand-in for the WebView: records calls, counts live players, swallows touches like a WebView does (taps are counted). */
class FakeSurface : PlayerSurface {
    val live = mutableMapOf<String, FakePlayer>()
    var maxLive = 0
    val taps = mutableMapOf<String, Int>()
    /** Drags that reached the player untouched (nobody consumed them before it), e.g. a horizontal seek. */
    val drags = mutableMapOf<String, Int>()
    private val ready = mutableMapOf<String, () -> Unit>()
    private val errors = mutableMapOf<String, () -> Unit>()

    fun playing() = live.values.filter { it.playing }.map { it.id }.toSet()
    fun ready(id: String) = ready.getValue(id)()
    fun fail(id: String) = errors.getValue(id)()

    @Composable
    override fun Content(item: FeedItem, modifier: Modifier, onReady: () -> Unit, onError: () -> Unit, bind: (FeedPlayer?) -> Unit) {
        val player = remember { FakePlayer(item.videoId) }
        val id = item.videoId
        val r = rememberUpdatedState(onReady)
        val e = rememberUpdatedState(onError)
        DisposableEffect(Unit) {
            live[id] = player
            maxLive = maxOf(maxLive, live.size)
            ready[id] = { r.value() }
            errors[id] = { e.value() }
            onDispose { live.remove(id); ready.remove(id); errors.remove(id) }
        }
        SideEffect { bind(player) }
        DisposableEffect(Unit) { onDispose { bind(null) } }
        Box(
            modifier.testTag("player-$id").background(Color(0xFF4A423C)).pointerInput(Unit) { swallowLikeAWebView({ taps[id] = (taps[id] ?: 0) + 1 }) { drags[id] = (drags[id] ?: 0) + 1 } },
            contentAlignment = Alignment.Center,
        ) { Text("Player ${item.videoId}", color = Color(0xFFF7EDE6)) }
    }
}

/**
 * Like the WebView in its AndroidView: every touch on the player is taken (consumed), so the pager's own drag never sees
 * it. Only a parent that looks earlier (PointerEventPass.Initial, A2) can page; a touch it takes is no tap.
 */
private suspend fun PointerInputScope.swallowLikeAWebView(onTap: () -> Unit, onDrag: () -> Unit = {}) = awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    var stolen = down.isConsumed
    down.consume()
    var moved = false
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        if (change.isConsumed) stolen = true
        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
        if (!change.pressed) { if (!stolen) { if (moved) onDrag() else onTap() }; break }
        change.consume()
    }
}
