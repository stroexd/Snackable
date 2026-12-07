package app.snackable.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.snackable.FeedRepository
import app.snackable.FeedState
import app.snackable.QuickSaveResult
import app.snackable.QuickSaveTexts
import app.snackable.R
import app.snackable.SnackableApp
import app.snackable.SnackableViewModel
import app.snackable.canonicalKey
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.isOnline
import app.snackable.ui.theme.DarkColors
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.snack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

// "Snack-Feed" (DESIGN.md 4.7): a vertical pager, one video per screen. Each page = stage (9:16, the official player, nothing of
// Snackable on top of it) + bar (creator, mute, original, "Rezept speichern"); landscape: stage left, column right.

/** What the screen needs from the feed data (the real one is [FeedRepository]); tests plug in a fake. */
interface FeedPort {
    val items: StateFlow<FeedState>
    fun retry()
    /** The video is now the current one. */
    fun markSeen(videoId: String)
    fun saveFromFeed(item: FeedItem): QuickSaveResult
    /** The feed screen left the foreground: no more TikTok requests until a page is shown again. */
    fun background() {}
}

/** [FeedRepository] behind [FeedPort]; the repository is only created (and so only loads) when the screen first reads it. */
class RepositoryFeedPort(repo: () -> FeedRepository) : FeedPort {
    private val r by lazy(repo)
    override val items: StateFlow<FeedState> get() = r.items
    override fun retry() = r.retry()
    override fun markSeen(videoId: String) = r.markSeen(videoId)
    override fun saveFromFeed(item: FeedItem) = r.saveFromFeed(item)
    override fun background() = r.background()
}

/** The feed's state for the life of the ViewModel: it survives rotation and leaving to the library and back (AC 4). */
class FeedSession {
    var muted by mutableStateOf(false)
    var pageId: String? = null
    var pageIndex = 0
    /** Videos saved by a tap here since the button last said "Gespeichert"; a second tap moves them to "Schon gespeichert". */
    val justSaved = mutableStateSetOf<String>()
}

/** Videos per stage: it is 9:16, and the bar sits right under it. Portrait leftovers: below 16 dp left and right the stage takes the full width. */
internal fun stageSize(availW: Int, availH: Int, minMargin: Int): Pair<Int, Int> {
    val w = minOf(availW, availH * 9 / 16)
    return if (availW - w < minMargin) availW to availH else w to w * 16 / 9
}

@Composable
fun FeedScreen(vm: SnackableViewModel) {
    val app = LocalContext.current.applicationContext as SnackableApp
    val recipes by vm.recipes.collectAsState()
    FeedContent(
        feed = vm.feedPort, surface = app.playerSurface, session = vm.feedSession, recipes = recipes,
        online = rememberOnline(), touchExploring = rememberTouchExploring(), resumed = rememberResumed(), onBack = vm::back,
    )
}

@Composable
private fun rememberOnline(): Boolean {
    val ctx = LocalContext.current.applicationContext
    var online by remember { mutableStateOf(isOnline(ctx)) }
    DisposableEffect(ctx) {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
            override fun onLost(network: Network) { online = isOnline(ctx) }
        }
        val _ = runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose { val _ = runCatching { cm?.unregisterNetworkCallback(callback) } }
    }
    return online
}

/** TalkBack (touch exploration) on: no autoplay, sound and speech would overlap (DESIGN.md 6). */
@Composable
private fun rememberTouchExploring(): Boolean {
    val am = LocalContext.current.applicationContext.getSystemService(AccessibilityManager::class.java)
    var on by remember { mutableStateOf(am?.isTouchExplorationEnabled == true) }
    DisposableEffect(am) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        am?.addTouchExplorationStateChangeListener(listener)
        onDispose { am?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/** False from ON_PAUSE on (app in the background, screen off, another app on top): the players pause. */
@Composable
private fun rememberResumed(): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumed = true else if (event == Lifecycle.Event.ON_PAUSE) resumed = false
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}

/** Everything the pages share. */
private class FeedEnv(
    val feed: FeedPort, val surface: PlayerSurface, val session: FeedSession, val recipes: List<Recipe>?,
    val online: Boolean, val touchExploring: Boolean, val resumed: Boolean, val onBack: () -> Unit,
)

@Composable
fun FeedContent(
    feed: FeedPort, surface: PlayerSurface, session: FeedSession, recipes: List<Recipe>?,
    online: Boolean, touchExploring: Boolean, resumed: Boolean, onBack: () -> Unit,
) {
    val env = FeedEnv(feed, surface, session, recipes, online, touchExploring, resumed, onBack)
    LaunchedEffect(resumed) { if (!resumed) feed.background() } // Entscheidung §6.6 a: in the background no more TikTok requests
    val state by feed.items.collectAsState()
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).windowInsetsPadding(SafeBars)
            .semantics { paneTitle = "Snack-Feed" },
    ) {
        val land = maxWidth > maxHeight
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { FeedBody(state, env, land) }
    }
}

@Composable
private fun FeedBody(state: FeedState, env: FeedEnv, land: Boolean) {
    val feed = env.feed
    val onBack = env.onBack
    run {
        when (val s = state) {
            FeedState.Loading -> LoadingPage(land, onBack)
            FeedState.Offline -> MessagePage(
                "Keine Verbindung", "Der Snack-Feed braucht Internet. Deine Rezepte in der Bibliothek gehen auch offline.", null,
                "Erneut versuchen", feed::retry, land, onBack,
            )
            FeedState.Unavailable -> UnavailablePage(land, onBack)
            is FeedState.Ready -> if (s.items.isEmpty()) UnavailablePage(land, onBack) else FeedPager(s.items, env, land)
        }
    }
}

/** Previous, current, next (entscheidung_feed.md §2, AC 3). */
private const val MAX_PLAYERS = 3

private const val SHARE_HINT = "Tippe in TikTok, Instagram oder YouTube bei einem Video auf „Teilen“ und wähle Snackable."

@Composable
private fun UnavailablePage(land: Boolean, onBack: () -> Unit) = MessagePage(
    "Feed gerade nicht verfügbar", "YouTube, TikTok und Instagram liefern gerade keine Videos. Probier es später noch einmal.",
    "Speichern geht trotzdem: $SHARE_HINT", "Zur Bibliothek", onBack, land, onBack,
)

// ---------- pager ----------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedPager(items: List<FeedItem>, env: FeedEnv, land: Boolean) {
    val latest = rememberUpdatedState(items)
    val session = env.session
    val start = remember { items.indexOfFirst { it.videoId == session.pageId }.takeIf { it >= 0 } ?: session.pageIndex.coerceIn(0, items.size) }
    val pager = rememberPagerState(initialPage = start) { latest.value.size + 1 } // + the last page "Alles gesehen"
    // Pages that hold a player right now. A page that comes near during a swipe is composed before the one that left is
    // disposed; it waits for a free slot (one frame), so there are never more than 3 WebViews, also not for that frame.
    val slots = remember { mutableStateSetOf<Int>() }
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { page ->
            val item = latest.value.getOrNull(page)
            session.pageIndex = page
            session.pageId = item?.videoId
            item?.let { env.feed.markSeen(it.videoId) } // the repository loads more when fewer than 5 unseen are left
        }
    }
    val zones = remember { SwipeZones() }
    CompositionLocalProvider(LocalSwipeZones provides zones) {
    VerticalPager(
        state = pager,
        modifier = Modifier.fillMaxSize().pagerSwipe(pager, zones),
        beyondViewportPageCount = 1, // previous, current, next: at most 3 WebViews
        flingBehavior = PagerDefaults.flingBehavior(pager, pagerSnapDistance = PagerSnapDistance.atMost(1)),
        key = { latest.value.getOrNull(it)?.videoId ?: "end" },
    ) { page ->
        val item = items.getOrNull(page)
        val current = pager.currentPage == page
        val near = abs(page - pager.currentPage) <= 1 // previous, current, next: only these have a player (at most 3 WebViews, also mid-swipe)
        // Pre-loaded neighbours are not for TalkBack: only the current page is read.
        Box(Modifier.fillMaxSize().then(if (current) Modifier else Modifier.clearAndSetSemantics { })) {
            if (item == null) {
                MessagePage(
                    "Alles gesehen", "Neue Videos kommen, sobald die Creator welche hochladen.", "Bis dahin: $SHARE_HINT",
                    "Zur Bibliothek", env.onBack, land, env.onBack,
                )
            } else {
                VideoPage(item, page, current, near, land, env, pager, slots)
            }
        }
    }
    }
}

/** Page change when the drag covers at least this share of the page height (DESIGN.md 4.7 "Wischgeste (D1)", AC 6.5-1). */
internal const val SWIPE_DISTANCE_FRACTION = 0.15f

/** Page change when the finger leaves faster than this (dp per second) in one direction. */
internal const val SWIPE_VELOCITY_DP = 120

/** A flick counts only from this distance (dp), so a twitch right after the touch slop does not page. */
internal const val SWIPE_MIN_FLICK_DP = 24

/** Where the swipe must leave a drag to something else: the landscape column while it scrolls (D1 rule 7). */
internal class SwipeZones {
    var pager: LayoutCoordinates? = null
    val scrollableRails = mutableMapOf<Any, Rect>() // window coordinates
}

internal val LocalSwipeZones = staticCompositionLocalOf { SwipeZones() }

/** Pure decision of D1 rule 4: [d] = start y - current y (px, up is positive), [v] = -velocity y (px/s). Returns the page offset -1, 0 or 1. */
internal fun swipeTarget(d: Float, v: Float, height: Float, minFlickPx: Float, velocityPx: Float): Int {
    val r = if (d > 0) 1 else if (d < 0) -1 else 0
    return when {
        r == 0 -> 0
        abs(d) >= minFlickPx && v * r >= velocityPx -> r
        abs(d) >= SWIPE_DISTANCE_FRACTION * height && v * r > -velocityPx -> r
        else -> 0
    }
}

/**
 * A1/A2/C5: a vertical drag anywhere in the feed (stage and bar) goes to the pager once it passes the touch slop and is mostly
 * vertical. Sits on the fixed VerticalPager, not on a page: a page moves along with the drag, so its local coordinates would
 * swallow the distance and the speed. Looked at in the Initial pass, before the player's WebView and the buttons (a drag that starts
 * on a button pages and the button sees a cancelled press); taps and horizontal gestures are left alone. At most one page per gesture.
 */
@Composable
internal fun Modifier.pagerSwipe(pager: PagerState, zones: SwipeZones): Modifier {
    val scope = rememberCoroutineScope()
    return onGloballyPositioned { zones.pager = it }.pointerInput(pager) {
        val velocityPx = SWIPE_VELOCITY_DP.dp.toPx()
        val minFlickPx = SWIPE_MIN_FLICK_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val inRail = zones.pager?.takeIf { it.isAttached }?.localToWindow(down.position)?.let { w -> zones.scrollableRails.values.any { w in it } } == true
            val startPage = pager.currentPage
            val height = size.height.toFloat()
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var total = Offset.Zero
            var applied = 0f
            var dragging = false
            fun follow(wanted: Float) { // one page in each direction at most
                val next = wanted.coerceIn(-height, height)
                pager.dispatchRawDelta(next - applied)
                applied = next
            }
            while (!inRail) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                tracker.addPosition(change.uptimeMillis, change.position)
                total += change.positionChange()
                if (!dragging) {
                    if (total.getDistance() <= viewConfiguration.touchSlop) continue
                    if (abs(total.y) <= abs(total.x)) break // horizontal (seek bar etc.): the player's
                    dragging = true
                }
                follow(-total.y)
                change.consume()
            }
            if (dragging) {
                val offset = swipeTarget(-total.y, -tracker.calculateVelocity().y, height, minFlickPx, velocityPx)
                val target = (startPage + offset).coerceIn(0, pager.pageCount - 1)
                scope.launch { pager.animateScrollToPage(target) }
            }
        }
    }
}

// ---------- one video ----------

@Composable
private fun VideoPage(item: FeedItem, index: Int, current: Boolean, near: Boolean, land: Boolean, env: FeedEnv, pager: PagerState, slots: MutableSet<Int>) {
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var player by remember { mutableStateOf<FeedPlayer?>(null) }
    val offline = !env.online && !ready
    val muted = env.session.muted

    // Only the page that is more than half visible plays; with TalkBack nothing starts by itself (the player's own button does).
    val visible = current && env.resumed
    val autoplay = visible && !env.touchExploring
    LaunchedEffect(player, visible, autoplay) { player?.let { if (!visible) it.pause() else if (autoplay) it.play() } }
    LaunchedEffect(player, muted) { player?.setMuted(muted) }
    DisposableEffect(player) { val p = player; onDispose { p?.pause() } }
    LaunchedEffect(near) { if (!near) ready = false } // its player is gone; a new one loads when the page is near again
    // The connection came back before the player was ready: load again by itself.
    var wasOffline by remember { mutableStateOf(false) }
    LaunchedEffect(env.online) {
        if (!env.online) wasOffline = true else if (wasOffline) { wasOffline = false; if (!ready) { failed = false; attempt++ } }
    }

    val libraryHas = env.recipes?.any { it.canonicalKey() == item.key } == true
    val label = when {
        !libraryHas -> SaveLabel.Idle
        item.videoId in env.session.justSaved -> SaveLabel.Saved
        else -> SaveLabel.Already
    }
    val save: () -> Unit = {
        when (env.feed.saveFromFeed(item)) {
            QuickSaveResult.SAVED -> env.session.justSaved += item.videoId
            QuickSaveResult.ALREADY_SAVED -> env.session.justSaved -= item.videoId
            QuickSaveResult.FAILED -> Toast.makeText(context, QuickSaveTexts.FAILED, Toast.LENGTH_SHORT).show()
            QuickSaveResult.NOT_A_VIDEO -> Unit
        }
    }
    val original = { openOriginal(context, item) }
    val hasMute = item.platform != Platform.INSTAGRAM // Instagram plays only by the user's own tap in the embed: a mute switch would lie
    val hint = item.platform == Platform.INSTAGRAM && !failed && !offline // nothing to tap on a card
    val actions = PageActions(env.onBack, { env.session.muted = it }, original, save)

    PageFrame(
        land = land,
        stage = {
            Stage(Modifier.testTag("stage")) {
                when {
                    offline -> StageMessage(
                        R.drawable.ic_cloud_off, "Keine Verbindung", "Das Video lädt, sobald du wieder online bist.", null,
                        "Erneut versuchen", if (land) null else R.drawable.ic_refresh, { failed = false; attempt++ }, land,
                    )
                    failed -> PlayFailedCard(item.platform.label, land, { failed = false; attempt++ }, original)
                    else -> {
                        if (near && (index in slots || slots.size < MAX_PLAYERS)) key(attempt) {
                            DisposableEffect(Unit) { slots += index; onDispose { slots -= index } }
                            env.surface.Content(item, Modifier.fillMaxSize(), { ready = true }, { failed = true }, { player = it })
                        }
                        AnimatedVisibility(!ready, Modifier.fillMaxSize(), enter = EnterTransition.None, exit = fadeOut(tween(Durations.SHORT))) {
                            LoadingStage(item.posterUrl)
                        }
                    }
                }
            }
        },
        bar = {
            Column(Modifier.fillMaxWidth().padding(top = Spacing.xxs, bottom = Spacing.xs)) {
                Row(Modifier.fillMaxWidth().heightIn(min = Sizes.minTouch).padding(horizontal = Spacing.xxs), verticalAlignment = Alignment.CenterVertically) {
                    BackButton(actions.back)
                    CreatorBlock(item, index, current, pager, Modifier.weight(1f).padding(start = Spacing.xxs), 1, hint)
                    if (hasMute) MuteSwitch(muted, actions.mute)
                    OriginalButton(item, actions.original)
                }
                Spacer(Modifier.height(Spacing.xxs))
                SaveButton(label, !offline, actions.save, Modifier.padding(horizontal = Spacing.md))
            }
        },
        rail = {
            RailColumn(
                top = { BackRow(actions.back) },
                bottom = {
                    CreatorBlock(item, index, current, pager, Modifier.fillMaxWidth(), 2, hint)
                    Spacer(Modifier.height(Spacing.md))
                    SaveButton(label, !offline, actions.save, Modifier)
                    Spacer(Modifier.height(Spacing.xs))
                    Row(Modifier.fillMaxWidth().heightIn(min = Sizes.minTouch), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(actions.original, Modifier.semantics { contentDescription = "Im Original öffnen auf ${item.platform.label}" }) {
                            Icon(painterResource(R.drawable.ic_open_in_new), null, Modifier.size(18.dp))
                            Text("Im Original öffnen", Modifier.padding(start = Spacing.xs))
                        }
                        Spacer(Modifier.weight(1f))
                        if (hasMute) MuteSwitch(muted, actions.mute)
                    }
                },
            )
        },
    )
}

private class PageActions(val back: () -> Unit, val mute: (Boolean) -> Unit, val original: () -> Unit, val save: () -> Unit)

internal fun openOriginal(context: Context, item: FeedItem) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val _ = runCatching { context.startActivity(intent) }
}

// ---------- layout ----------

/** Portrait: stage (as large as fits, 9:16) with the bar right under it, the leftover split above and below. Landscape: stage and a 320 dp column side by side, centred. */
@Composable
private fun PageFrame(land: Boolean, stage: @Composable () -> Unit, bar: @Composable () -> Unit, rail: @Composable ColumnScope.() -> Unit) {
    if (land) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val stageH = maxHeight
            val stageW = stageH * 9 / 16
            val gap = Spacing.lg
            val railW = minOf(Sizes.feedRail, (maxWidth - stageW - gap).coerceAtLeast(0.dp))
            val left = ((maxWidth - stageW - gap - railW) / 2).coerceAtLeast(0.dp)
            Row(Modifier.fillMaxSize().padding(start = left)) {
                Box(Modifier.size(stageW, stageH)) { stage() }
                Spacer(Modifier.width(gap))
                Column(Modifier.width(railW).fillMaxHeight(), content = rail)
            }
        }
    } else {
        Layout(
            content = { Box { stage() }; Box { bar() } },
            modifier = Modifier.fillMaxSize(),
        ) { measurables, c ->
            val w = c.maxWidth
            val h = c.maxHeight
            val barP = measurables[1].measure(Constraints(minWidth = w, maxWidth = w, maxHeight = h))
            val (sw, sh) = stageSize(w, h - barP.height, 16.dp.roundToPx())
            val stageP = measurables[0].measure(Constraints.fixed(sw, sh))
            val top = ((h - sh - barP.height) / 2).coerceAtLeast(0)
            layout(w, h) {
                stageP.place((w - sw) / 2, top)
                barP.place(0, top + sh)
            }
        }
    }
}

/** The landscape column: [top] fixed at the top, [bottom] at the bottom; when it is too tall only this column scrolls. */
@Composable
private fun RailColumn(top: @Composable ColumnScope.() -> Unit, bottom: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val zones = LocalSwipeZones.current
    val key = remember { Any() }
    DisposableEffect(Unit) { onDispose { zones.scrollableRails.remove(key) } }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { c ->
        if (scroll.maxValue > 0 && c.isAttached) zones.scrollableRails[key] = c.boundsInWindow() else zones.scrollableRails.remove(key)
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Column(Modifier.heightIn(min = this@BoxWithConstraints.maxHeight).fillMaxWidth().padding(bottom = Spacing.sm), verticalArrangement = Arrangement.SpaceBetween) {
                Column(content = top)
                Column(content = bottom)
            }
        }
    }
}

@Composable
private fun StageTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = DarkColors, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)

/** The stage: scharfkantig, `snack.stage` in light and dark; what Snackable shows on it (no player yet) uses the dark scheme. */
@Composable
private fun Stage(modifier: Modifier, content: @Composable () -> Unit) {
    StageTheme {
        CompositionLocalProvider(LocalContentColor provides DarkColors.onSurface) {
            Box(modifier.fillMaxSize().background(MaterialTheme.snack.stage), content = { content() })
        }
    }
}

/**
 * Poster (Fit, no crop, fades in when it has loaded; none = plain stage) under a round badge with the spinner and, from 1 s,
 * "Video lädt…". The poster is no player: it only sits over the not yet ready WebView and goes with it (D3).
 */
@Composable
private fun LoadingStage(posterUrl: String?) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(1000); slow = true }
    val source = LocalPosterSource.current
    val widthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
    val poster by produceState<ImageBitmap?>(null, posterUrl, source) { value = posterUrl?.let { runCatching { source.load(it, widthPx) }.getOrNull() } }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(poster != null, Modifier.fillMaxSize(), enter = fadeIn(tween(Durations.SHORT)), exit = ExitTransition.None) {
            poster?.let { Image(it, null, Modifier.fillMaxSize().testTag("poster"), contentScale = ContentScale.Fit) }
        }
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.snack.stage.copy(alpha = 0.85f)).padding(Spacing.sm)
                .semantics(mergeDescendants = true) { contentDescription = "Video lädt" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(Modifier.size(32.dp), color = MaterialTheme.colorScheme.primary)
            if (slow) Text("Video lädt…", Modifier.padding(top = Spacing.xs), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * One card for "gesperrt" and "lädt nicht" (player error or 15 s without ready): retry (new player, `attempt++`) and the original.
 * Landscape: only retry (the column has the original). From font scale 1.5 the text and the hint go, so it fits without scrolling.
 */
@Composable
private fun PlayFailedCard(platform: String, land: Boolean, onRetry: () -> Unit, onOriginal: () -> Unit) {
    val big = LocalDensity.current.fontScale >= 1.5f
    Column(
        Modifier.fillMaxSize().padding(if (land) Spacing.md else Spacing.xl).semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(R.drawable.ic_videocam_off), null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Video spielt nicht", Modifier.padding(top = Spacing.sm).semantics { heading() }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (!big) Text(
            if (land) "Es lädt gerade nicht oder darf hier nicht laufen."
            else "Es lädt gerade nicht, wurde entfernt, oder der Creator erlaubt das Abspielen hier nicht.",
            Modifier.padding(top = Spacing.sm), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        FilledTonalButton(onRetry, Modifier.padding(top = Spacing.md).heightIn(min = Sizes.feedButton)) {
            if (!land) Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
            Text("Erneut versuchen", Modifier.padding(start = if (land) 0.dp else Spacing.xs))
        }
        if (!land) TextButton(onOriginal, Modifier.padding(top = Spacing.xs).heightIn(min = Sizes.minTouch).semantics { contentDescription = "Im Original öffnen auf $platform" }) {
            Icon(painterResource(R.drawable.ic_open_in_new), null, Modifier.size(18.dp))
            Text("Im Original öffnen", Modifier.padding(start = Spacing.xs))
        }
        if (!big) Text(
            if (land) "Öffne es im Original oder wisch weiter." else "Wisch weiter zum nächsten Video.",
            Modifier.padding(top = Spacing.sm), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
    }
}

/** Video error / no connection on the stage: instead of the player, never over it. */
@Composable
private fun StageMessage(
    icon: Int, title: String, text: String, hint: String?, button: String?, buttonIcon: Int?, onButton: () -> Unit, land: Boolean,
) {
    Column(
        Modifier.fillMaxSize().padding(if (land) Spacing.md else Spacing.xl).semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon), null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, Modifier.padding(top = Spacing.sm).semantics { heading() }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(text, Modifier.padding(top = Spacing.sm), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (button != null) {
            FilledTonalButton(onButton, Modifier.padding(top = Spacing.md).heightIn(min = Sizes.feedButton)) {
                if (buttonIcon != null) Icon(painterResource(buttonIcon), null, Modifier.size(18.dp))
                Text(button, Modifier.padding(start = if (buttonIcon != null) Spacing.xs else 0.dp))
            }
        }
        if (hint != null) Text(hint, Modifier.padding(top = Spacing.sm), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// ---------- bar parts ----------

@Composable
private fun BackButton(onBack: () -> Unit) =
    IconButton(onBack, Modifier.size(Sizes.minTouch)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }

@Composable
private fun BackRow(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = Sizes.minTouch), verticalAlignment = Alignment.CenterVertically) {
        BackButton(onBack)
        Text("Snack-Feed", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * "Pfannenglück" / "YouTube" or "TikTok · @handle" / "Instagram · @handle"; Instagram has a third line with the hint to tap the video.
 * One node for TalkBack; the live region announces it when the page snaps in.
 */
@Composable
private fun CreatorBlock(item: FeedItem, index: Int, current: Boolean, pager: PagerState, modifier: Modifier, nameLines: Int, hint: Boolean = false) {
    val scope = rememberCoroutineScope()
    val sub = if (item.platform != Platform.YOUTUBE && item.creatorHandle.isNotBlank()) "${item.platform.label} · ${item.creatorHandle}" else item.platform.label
    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "Video ${index + 1}: ${item.creatorName}, ${item.platform.label}" + if (hint) ". Zum Abspielen aufs Video doppeltippen." else ""
            if (current) liveRegion = LiveRegionMode.Polite
            customActions = buildList {
                if (index > 0) add(CustomAccessibilityAction("Vorheriges Video") { scope.launch { pager.animateScrollToPage(index - 1) }; true })
                add(CustomAccessibilityAction("Nächstes Video") { scope.launch { pager.animateScrollToPage(index + 1) }; true })
            }
        },
    ) {
        Text(item.creatorName, style = MaterialTheme.typography.titleMedium, maxLines = nameLines, overflow = TextOverflow.Ellipsis)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (hint) Row {
            Icon(painterResource(R.drawable.ic_touch_app), null, Modifier.size(16.dp).padding(top = 1.dp), tint = MaterialTheme.colorScheme.onSurface)
            Text(
                "Tippe aufs Video zum Abspielen", Modifier.padding(start = Spacing.xxs),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2,
            )
        }
    }
}

/** A Switch for TalkBack ("Stumm", an/aus); the state is never colour alone: the icon changes and a disc sits behind it. */
@Composable
private fun MuteSwitch(muted: Boolean, onChange: (Boolean) -> Unit) {
    Box(
        Modifier.size(Sizes.minTouch).clip(CircleShape)
            .toggleable(value = muted, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = "Stumm" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).then(if (muted) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume_up), null, Modifier.size(24.dp),
                tint = if (muted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun OriginalButton(item: FeedItem, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(Sizes.minTouch).semantics { contentDescription = "Im Original öffnen auf ${item.platform.label}" }) {
        Icon(painterResource(R.drawable.ic_open_in_new), null)
    }
}

private enum class SaveLabel(val text: String) { Idle("Rezept speichern"), Saved("Gespeichert"), Already("Schon gespeichert") }

/** Filled "Rezept speichern" → Tonal ✓ "Gespeichert" / "Schon gespeichert". Stays enabled when saved; the text is a polite live region (replaces the toast). */
@Composable
private fun SaveButton(label: SaveLabel, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val saved = label != SaveLabel.Idle
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (saved) scheme.secondaryContainer else scheme.primary, tween(Durations.SHORT), label = "saveContainer")
    val content by animateColorAsState(if (saved) scheme.onSecondaryContainer else scheme.onPrimary, tween(Durations.SHORT), label = "saveContent")
    Button(
        onClick,
        modifier.fillMaxWidth().heightIn(min = Sizes.feedButton),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = container, contentColor = content,
            disabledContainerColor = scheme.onSurface.copy(alpha = 0.12f), disabledContentColor = scheme.onSurface.copy(alpha = 0.55f),
        ),
    ) {
        if (saved) Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) else Icon(painterResource(R.drawable.ic_save_recipe), null, Modifier.size(18.dp))
        Text(label.text, Modifier.padding(start = Spacing.xs).semantics { liveRegion = LiveRegionMode.Polite })
    }
}

// ---------- whole-page states ----------

@Composable
private fun LoadingPage(land: Boolean, onBack: () -> Unit) {
    val skeleton = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(Modifier.fillMaxSize()) {
        if (!land) BackRow(onBack)
        Box(Modifier.weight(1f)) {
            PageFrame(
                land = land,
                stage = {
                    Stage(Modifier) {
                        Column(
                            Modifier.fillMaxSize().semantics(mergeDescendants = true) { contentDescription = "Snack-Feed wird geladen"; liveRegion = LiveRegionMode.Polite },
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CircularProgressIndicator(Modifier.size(32.dp), color = MaterialTheme.colorScheme.primary)
                            Text("Videos werden geladen…", Modifier.padding(top = Spacing.sm), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                bar = {
                    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.md).padding(top = Spacing.xs, bottom = Spacing.xs).clearAndSetSemantics { }) {
                        Skeleton(150, 14, skeleton); Spacer(Modifier.height(Spacing.xs)); Skeleton(72, 10, skeleton)
                        Spacer(Modifier.height(Spacing.xs))
                        Box(Modifier.fillMaxWidth().height(Sizes.feedButton).clip(Pill).background(skeleton))
                    }
                },
                rail = {
                    RailColumn(
                        top = { BackRow(onBack) },
                        bottom = {
                            Column(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                                Skeleton(150, 14, skeleton); Spacer(Modifier.height(Spacing.xs)); Skeleton(72, 10, skeleton)
                                Spacer(Modifier.height(Spacing.md))
                                Box(Modifier.fillMaxWidth().height(Sizes.feedButton).clip(Pill).background(skeleton))
                            }
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun Skeleton(w: Int, h: Int, color: androidx.compose.ui.graphics.Color) =
    Box(Modifier.size(w.dp, h.dp).clip(Pill).background(color))

/** Offline without a video, all sources out, end of the list: the whole page, one primary button; landscape in two columns so nothing scrolls. */
@Composable
private fun MessagePage(title: String, text: String, extra: String?, button: String, onButton: () -> Unit, land: Boolean, onBack: () -> Unit) {
    val titleStyle = MaterialTheme.typography.headlineMedium
    val body = MaterialTheme.typography.bodyLarge
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize()) {
        BackRow(onBack)
        if (land) {
            Row(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, Modifier.semantics { heading() }, style = titleStyle)
                    Text(text, Modifier.padding(top = Spacing.sm), style = body, color = muted)
                }
                Column(Modifier.weight(1f)) {
                    if (extra != null) Text(extra, Modifier.padding(bottom = Spacing.md), style = body, color = muted)
                    PrimaryButton(onButton, Modifier.fillMaxWidth().heightIn(min = Sizes.buttonHeight)) { Text(button) }
                }
            }
        } else {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.md).widthIn(max = Sizes.contentMaxWidth),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(title, Modifier.semantics { heading() }, style = titleStyle)
                Text(text, Modifier.padding(top = Spacing.sm), style = body, color = muted)
                if (extra != null) Text(extra, Modifier.padding(top = Spacing.md), style = body, color = muted)
                PrimaryButton(onButton, Modifier.padding(top = Spacing.lg).fillMaxWidth().heightIn(min = Sizes.buttonHeight)) { Text(button) }
            }
        }
    }
}
