package app.snackable

import app.snackable.data.Creator
import app.snackable.extract.HttpException
import app.snackable.extract.parseTiktokEmbedIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException

const val HOUR_MS = 3_600_000L
const val YOUTUBE_CACHE_MS = 12 * HOUR_MS
const val TIKTOK_CACHE_MS = 24 * HOUR_MS
/** A YouTube channel that failed, and TikTok after a refusal, rest this long. */
const val REST_MS = 24 * HOUR_MS
const val TIKTOK_GAP_MS = 2_000L
const val MAX_PER_CHANNEL = 30

/** The raw YouTube source: the video ids of a playlist (newest first). Throws when the playlist cannot be read. */
interface YoutubePlaylistSource {
    suspend fun playlist(playlist: String): List<String>
    /** Frees what the source holds (the WebView) once a batch is done. */
    fun release() {}
}

/** The raw TikTok source: the HTML of `tiktok.com/embed/@handle`. Throws [HttpException] on 4xx/5xx, IOException when offline. */
interface TiktokEmbedSource {
    suspend fun embedHtml(handle: String): String
}

/** [ids] null = nothing to use; [fetched] = a real request or WebView run was made for it (not cache, not rest). */
class Pulled(val ids: List<String>?, val fetched: Boolean)

/**
 * Cache and limits in front of the two raw sources (Entscheidung §1): YouTube ids 12 h, a failed channel rests 24 h;
 * TikTok at most one request per creator per 24 h, one at a time, at least [TIKTOK_GAP_MS] apart, no retry, and after a
 * 4xx/429/captcha/changed structure no TikTok request at all for 24 h. State lives in [file] (JSON), time comes from [now].
 * While [isOnline] says no, a failure is not blamed on the channel or on TikTok and nothing is remembered.
 */
class FeedSources(
    private val youtube: YoutubePlaylistSource,
    private val tiktok: TiktokEmbedSource,
    private val file: File,
    private val now: () -> Long = System::currentTimeMillis,
    private val isOnline: () -> Boolean = { true },
    private val sleep: suspend (Long) -> Unit = { delay(it) },
    private val log: (String) -> Unit = {},
) {
    private val lock = Any()
    private val tiktokLock = Mutex()
    private val youtubeLock = Mutex()
    private var lastTiktokRequest = 0L
    private val cache: JSONObject = try { JSONObject(file.readText()) } catch (_: Exception) { JSONObject() }

    private fun section(name: String) = synchronized(lock) { cache.optJSONObject(name) ?: JSONObject().also { cache.put(name, it) } }

    private fun save() { synchronized(lock) { val _ = runCatching { file.writeText(cache.toString()) } } }

    /** Until when TikTok rests (0 = not). */
    fun tiktokRestUntil() = synchronized(lock) { cache.optLong("ttRest", 0) }

    fun releaseYoutube() = youtube.release()

    suspend fun youtubeIds(c: Creator): Pulled = youtubeLock.withLock {
        val key = c.playlist ?: return Pulled(null, false)
        val t = now()
        val entry = synchronized(lock) { section("yt").optJSONObject(key) }
        if (entry != null) {
            val ids = entry.optJSONArray("ids")?.strings().orEmpty()
            if (ids.isNotEmpty() && t - entry.optLong("at") < YOUTUBE_CACHE_MS) return Pulled(ids, false)
            if (t < entry.optLong("skip")) return Pulled(null, false)
        }
        try {
            val ids = youtube.playlist(key).filter { YT_ID.matches(it) }.distinct().take(MAX_PER_CHANNEL)
            if (ids.isEmpty()) throw IOException("empty playlist")
            synchronized(lock) { section("yt").put(key, JSONObject().put("at", t).put("ids", JSONArray(ids))) }
            save()
            Pulled(ids, true)
        } catch (e: Exception) {
            // A timeout of the source is a failed channel, not a cancellation of the batch (it would end the whole load).
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            if (isOnline()) {
                log("YouTube ${c.name} übersprungen: ${e.message}")
                synchronized(lock) { section("yt").put(key, JSONObject().put("skip", t + REST_MS)) }
                save()
            }
            Pulled(null, true)
        }
    }

    suspend fun tiktokIds(c: Creator): Pulled = tiktokLock.withLock {
        val t0 = now()
        val entry = synchronized(lock) { section("tt").optJSONObject(c.id) }
        if (entry != null && t0 - entry.optLong("at") < TIKTOK_CACHE_MS) return Pulled(entry.optJSONArray("ids")?.strings().orEmpty(), false)
        if (t0 < tiktokRestUntil()) return Pulled(null, false)
        val wait = lastTiktokRequest + TIKTOK_GAP_MS - t0
        if (lastTiktokRequest > 0 && wait > 0) sleep(wait)
        val t = now()
        lastTiktokRequest = t
        try {
            val ids = parseTiktokEmbedIds(tiktok.embedHtml(c.id)) ?: run {
                rest(t, "TikTok ruht: keine Daten im Embed von @${c.id}")
                return Pulled(null, true)
            }
            synchronized(lock) { section("tt").put(c.id, JSONObject().put("at", t).put("ids", JSONArray(ids.take(MAX_PER_CHANNEL)))) }
            save()
            Pulled(ids.take(MAX_PER_CHANNEL), true)
        } catch (e: HttpException) {
            if (e.code in 400..499) rest(t, "TikTok ruht: HTTP ${e.code} für @${c.id}") else log("TikTok @${c.id}: HTTP ${e.code}")
            tried(c, t)
            Pulled(null, true)
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            log("TikTok @${c.id}: ${e.message}") // offline or broken connection: nothing is blamed on TikTok
            tried(c, t)
            Pulled(null, true)
        }
    }

    /** At most one request per creator in 24 h, whatever came back (5xx, timeout); offline nothing reached TikTok, so it does not count. */
    private fun tried(c: Creator, t: Long) {
        if (!isOnline()) return
        synchronized(lock) { section("tt").put(c.id, JSONObject().put("at", t).put("ids", JSONArray())) }
        save()
    }

    private fun rest(t: Long, why: String) {
        if (!isOnline()) return
        log(why)
        synchronized(lock) { cache.put("ttRest", t + REST_MS) }
        save()
    }
}

private val YT_ID = Regex("""[A-Za-z0-9_-]{11}""")

private fun JSONArray.strings() = (0 until length()).map { getString(it) }
