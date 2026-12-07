package app.snackable

import app.snackable.data.Creator
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.dayOrder
import app.snackable.data.interleave
import app.snackable.data.mixFeed
import app.snackable.data.tiktokFeedItem
import app.snackable.data.youtubeFeedItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** What the Snack-Feed screen shows. */
sealed interface FeedState {
    /** First load (or after [FeedRepository.retry]). */
    data object Loading : FeedState
    /** [items] in feed order; only ever grows. Only while the start batch arrives is what lies after the current and next page mixed anew. */
    data class Ready(val items: List<FeedItem>) : FeedState
    /** No network: "Keine Verbindung" with "Erneut versuchen" ([FeedRepository.retry]). */
    data object Offline : FeedState
    /** Online, but no source gave anything: "Feed gerade nicht verfügbar". */
    data object Unavailable : FeedState
}

const val START_CREATORS = 3 // per platform, Entscheidung §2
const val MIN_UNSEEN = 5
const val MAX_SEEN = 2000
private const val MAX_MISSES = 4 // creators in a row that gave nothing: stop this batch

/**
 * Entscheidung §2 "Snack-Feed": which videos in which order. Lives in [SnackableApp] (application scope, like the
 * recipe store). Nothing is loaded before [items] is read for the first time.
 *
 * [savedKeys] gives the canonical video keys of the saved recipes; they are left out of every batch.
 */
class FeedRepository(
    private val creators: List<Creator>,
    private val sources: FeedSources,
    private val seenFile: File,
    private val savedKeys: () -> Set<String>,
    private val save: (String) -> QuickSaveResult,
    private val now: () -> Long = System::currentTimeMillis,
    private val isOnline: () -> Boolean = { true },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val _state = MutableStateFlow<FeedState>(FeedState.Loading)
    private val work = Mutex() // one batch at a time
    private val seenLock = Any()
    private val seen = LinkedHashSet<String>().also { set -> // oldest first
        val _ = runCatching { JSONArray(seenFile.readText()).let { a -> for (i in 0 until a.length()) set += a.getString(i) } }
    }
    private var seenVersion = 0 // guarded by [seenLock]
    private var seenWritten = 0 // guarded by [seenFile]
    private var started = false
    private var order = emptyMap<Platform, List<Creator>>()
    private val next = mutableMapOf(Platform.YOUTUBE to 0, Platform.TIKTOK to 0)
    private var list = emptyList<FeedItem>() // guarded by [work]
    private val shownNow = HashSet<String>() // video ids shown in this process (guarded by [seenLock])

    /** The feed. The first read starts the first load. */
    val items: StateFlow<FeedState>
        get() {
            synchronized(this) { if (started) return _state; started = true }
            scope.launch { start() }
            return _state
        }

    /** After "Keine Verbindung" / "Feed gerade nicht verfügbar": starts again from the first creator (failed ones are skipped at once). */
    fun retry() {
        scope.launch {
            work.withLock {
                if (_state.value is FeedState.Ready) return@launch
                _state.value = FeedState.Loading
            }
            start()
        }
    }

    /**
     * First video as soon as the first creator of each platform answered, the rest of the start batch right after
     * (Entscheidung §2: 3 per platform). Waiting for all 3 first could take ~40 s when YouTube channels time out.
     */
    private suspend fun start() {
        load(initial = true)
        repeat(START_CREATORS - 1) { load(initial = false, remix = true) }
    }

    /** Adds the next creator of each platform (if any). Does nothing while a load runs. */
    fun loadMore() {
        scope.launch { load(initial = false) }
    }

    /**
     * The video was shown (now the current one): remembered (at most [MAX_SEEN], newest kept) and moved to the end next time.
     * When fewer than [MIN_UNSEEN] unseen videos are left in the feed, the next creators are loaded.
     */
    fun markSeen(videoId: String) {
        val snapshot = synchronized(seenLock) {
            seen.remove(videoId)
            seen += videoId
            shownNow += videoId
            while (seen.size > MAX_SEEN) seen.remove(seen.first())
            ++seenVersion to seen.toList()
        }
        // Called on every page change (main thread): the file is written in [scope], newest list wins, via a temp file.
        scope.launch { writeSeen(snapshot.first, snapshot.second) }
        val ready = _state.value as? FeedState.Ready ?: return
        if (unseen(ready.items) < MIN_UNSEEN) loadMore()
    }

    private fun writeSeen(version: Int, ids: List<String>) {
        synchronized(seenFile) {
            if (version <= seenWritten) return
            seenWritten = version
            val tmp = File(seenFile.path + ".tmp")
            val _ = runCatching { tmp.writeText(JSONArray(ids).toString()); if (!tmp.renameTo(seenFile)) { seenFile.writeText(tmp.readText()); tmp.delete() } }
        }
    }

    fun isSeen(videoId: String) = synchronized(seenLock) { videoId in seen }

    private fun unseen(items: List<FeedItem>) = synchronized(seenLock) { items.count { it.videoId !in seen } }

    /** "Rezept speichern": the result is what the bar shows (SAVED → "Gespeichert", ALREADY_SAVED → "Schon gespeichert"). */
    fun saveFromFeed(item: FeedItem): QuickSaveResult = save(item.url)

    /**
     * [remix]: the rest of the start batch is mixed into what has not been shown yet (everything after the current and the
     * next page, which the pager already holds), so the first videos are not only the first two creators (device test 1).
     */
    private suspend fun load(initial: Boolean, remix: Boolean = false) {
        if (!work.tryLock()) return
        try {
            if (!initial && _state.value !is FeedState.Ready) return
            if (!isOnline()) {
                if (initial) _state.value = FeedState.Offline
                return
            }
            if (initial) {
                val day = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
                order = creators.groupBy { it.platform }.mapValues { dayOrder(it.value, day) }
                next[Platform.YOUTUBE] = 0
                next[Platform.TIKTOK] = 0
                list = emptyList()
            }
            val count = 1 // the start batch is completed by [start]
            val (yt, tt) = coroutineScope {
                val y = async { pull(Platform.YOUTUBE, count) }
                val t = async { pull(Platform.TIKTOK, count) }
                y.await() to t.await()
            }
            sources.releaseYoutube()
            val cut = if (!remix) list.size else synchronized(seenLock) { (list.indexOfLast { it.videoId in shownNow } + 2).coerceIn(0, list.size) }
            val head = list.take(cut)
            val waiting = list.drop(cut).groupBy { it.creatorKey }.values.toList()
            val shownCreators = head.map { it.creatorKey }.toSet()
            val groups = (waiting + interleave(yt, tt)).sortedBy { it.first().creatorKey in shownCreators } // new faces first
            val fresh = mixFeed(groups, savedKeys(), synchronized(seenLock) { seen.toSet() }, head.map { it.key }.toSet(), head.lastOrNull()?.creatorKey)
            list = head + fresh
            if (list.isNotEmpty()) _state.value = FeedState.Ready(list)
            else if (initial) _state.value = if (isOnline()) FeedState.Unavailable else FeedState.Offline
        } finally {
            work.unlock()
        }
    }

    /** The next [count] creators of [platform] that gave videos (a creator that gave nothing is passed over), as one list per creator. */
    private suspend fun pull(platform: Platform, count: Int): List<List<FeedItem>> {
        val all = order[platform].orEmpty()
        val groups = ArrayList<List<FeedItem>>()
        var misses = 0
        while (groups.size < count && next.getValue(platform) < all.size && misses < MAX_MISSES) {
            val c = all[next.getValue(platform)]
            next[platform] = next.getValue(platform) + 1
            val pulled = if (platform == Platform.YOUTUBE) sources.youtubeIds(c) else sources.tiktokIds(c)
            val ids = pulled.ids.orEmpty()
            if (ids.isNotEmpty()) groups += ids.map { if (platform == Platform.YOUTUBE) youtubeFeedItem(c, it) else tiktokFeedItem(c, it) }
            else if (pulled.fetched) misses++
        }
        return groups
    }
}
