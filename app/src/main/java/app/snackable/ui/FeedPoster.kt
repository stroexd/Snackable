package app.snackable.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Poster of a video for the loading state of the stage (DESIGN.md 4.7 D3). Decoration only: it is no player, it is never stored
 * (no file, not as a recipe image). Fails quietly: `null` = no poster, no error, no second try.
 */
fun interface PosterSource {
    suspend fun load(url: String, widthPx: Int): ImageBitmap?
}

val LocalPosterSource = staticCompositionLocalOf<PosterSource> { HttpPosterSource }

/** `HttpURLConnection` + `BitmapFactory` like [Thumb]; 5 s timeout; memory LRU of 12 posters by URL, nothing on disk. */
object HttpPosterSource : PosterSource {
    private const val TIMEOUT_MS = 5_000
    private const val CACHE_SIZE = 12
    private val cache = LruCache<String, ImageBitmap>(CACHE_SIZE)

    override suspend fun load(url: String, widthPx: Int): ImageBitmap? {
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = TIMEOUT_MS; readTimeout = TIMEOUT_MS }
                try {
                    if (conn.responseCode != 200) return@runCatching null
                    val bytes = conn.inputStream.use { it.readBytes() }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0) return@runCatching null
                    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(minOf(bounds.outWidth, bounds.outHeight), widthPx.coerceAtLeast(1)) }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()?.also { cache.put(url, it) }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }
}
