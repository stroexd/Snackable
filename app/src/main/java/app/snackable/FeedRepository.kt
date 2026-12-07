package app.snackable

import app.snackable.data.Creator
import app.snackable.data.FeedItem
import app.snackable.data.Platform
import app.snackable.data.CREATOR_WINDOW
import app.snackable.data.dayOrder
import app.snackable.data.instagramFeedItem
import app.snackable.data.mixFeed
import app.snackable.data.tiktokFeedItem
import app.snackable.data.youtubeFeedItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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

const val MIN_UNSEEN = 5
const val MAX_SEEN = 2000
private const val MAX_MISSES = 4 // TikTok creators in a row that gave nothing: stop this batch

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
    private var nextTiktok = 0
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
     * Entscheidung §6.4 Nr. 1: all YouTube channels (feeds, 4 at a time) and the Instagram reels of the APK at once, the first
     * video as soon as one of them has something; then TikTok creator by creator in the background, each mixed in behind the
     * current and the next page (TikTok keeps its limits: [FeedSources]).
     */
    private suspend fun start() {
        if (!begin()) return
        while (more()) Unit
    }

    /** Adds the next TikTok creator (if any). Does nothing while a load runs. */
    fun loadMore() {
        scope.launch { if (work.tryLock()) try { addNext() } finally { work.unlock() } }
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

    /** The first load: YouTube and Instagram, TikTok only when they gave nothing. False when there is no feed (state says why). */
    private suspend fun begin(): Boolean = work.withLock {
        if (!isOnline()) {
            _state.value = FeedState.Offline
            return false
        }
        val day = Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        order = creators.groupBy { it.platform }.mapValues { dayOrder(it.value, day) }
        nextTiktok = 0
        list = emptyList()
        val yt = coroutineScope { order[Platform.YOUTUBE].orEmpty().map { c -> async { sources.youtubeIds(c).ids.orEmpty().map { youtubeFeedItem(c, it) } } }.awaitAll() }
        val ig = order[Platform.INSTAGRAM].orEmpty().map { c -> c.reels.map { instagramFeedItem(c, it) } }
        val first = yt + ig
        if (first.any { it.isNotEmpty() }) publish(first) else addNext(untilSome = true)
        if (list.isEmpty()) _state.value = if (isOnline()) FeedState.Unavailable else FeedState.Offline
        return list.isNotEmpty()
    }

    /** One background step: the next TikTok creator. True while there may be more. */
    private suspend fun more(): Boolean = work.withLock {
        _state.value is FeedState.Ready && isOnline() && nextTiktok < order[Platform.TIKTOK].orEmpty().size && run { addNext(); true }
    }

    /** Pulls the next TikTok creator ([untilSome]: the next ones until one gave videos, at most [MAX_MISSES] failures) and mixes it in. Holds [work]. */
    private suspend fun addNext(untilSome: Boolean = false) {
        if (_state.value !is FeedState.Ready && !untilSome) return
        val all = order[Platform.TIKTOK].orEmpty()
        val groups = ArrayList<List<FeedItem>>()
        var misses = 0
        while (groups.isEmpty() && nextTiktok < all.size && misses < MAX_MISSES && isOnline()) {
            val c = all[nextTiktok++]
            val pulled = sources.tiktokIds(c)
            val ids = pulled.ids.orEmpty()
            if (ids.isNotEmpty()) groups += ids.map { tiktokFeedItem(c, it, pulled.covers[it]) }
            else if (pulled.fetched) misses++
            if (!untilSome) break
        }
        if (groups.isNotEmpty()) publish(groups)
    }

    /**
     * Mixes [groups] into the feed: everything after the current and the next page (the pager holds both already) is mixed
     * anew with them, so the list under the pager only grows behind the pages that were shown.
     */
    private fun publish(groups: List<List<FeedItem>>) {
        val cut = synchronized(seenLock) { (maxOf(list.indexOfLast { it.videoId in shownNow }, 0) + 2).coerceIn(0, list.size) }
        val head = list.take(cut)
        val waiting = list.drop(cut).groupBy { it.creatorKey }.values.toList()
        val fresh = mixFeed(waiting + groups, savedKeys(), synchronized(seenLock) { seen.toSet() }, head.map { it.key }.toSet(), head.takeLast(CREATOR_WINDOW))
        list = head + fresh
        if (list.isNotEmpty()) _state.value = FeedState.Ready(list)
    }
}
