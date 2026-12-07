package app.snackable

import android.util.Log
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * Diagnostic log of the Snack-Feed (Entscheidung Feed 6.4 Nr. 4): sources (count, duration), players (ready ms, error code, timeout),
 * JavaScript console errors. A ring of the last [MAX_LINES] lines with a time stamp, thread-safe, also sent to `Log.i`.
 * Only the debug build shows it (tab "Feed-Log" of the embed spike); the release build just has `Log.i`.
 */
object FeedLog {
    internal const val MAX_LINES = 300
    private const val TAG = "SnackFeed"
    private val ring = ArrayDeque<String>()
    private val format = SimpleDateFormat("HH:mm:ss.SSS", Locale.GERMANY)

    fun add(line: String) {
        synchronized(ring) {
            ring.addLast("${format.format(Date())} $line")
            while (ring.size > MAX_LINES) ring.removeFirst()
        }
        runCatching { Log.i(TAG, line) } // plain JVM tests have no Log
    }

    /** Oldest first. */
    fun lines(): List<String> = synchronized(ring) { ring.toList() }

    internal fun clear() = synchronized(ring) { ring.clear() }
}
