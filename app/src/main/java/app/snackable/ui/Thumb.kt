package app.snackable.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.snackable.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

// Tiny thumbnail store instead of an image library: memory LRU → filesDir/thumbs/<id>.jpg (≈480 px JPEG) → network once.
// Remote thumbnail URLs (TikTok/Instagram CDNs) expire, so the file is the photo; the URL is only used to fetch it.

const val THUMB_WIDTH = 480

fun thumbFile(filesDir: File, id: Long) = File(filesDir, "thumbs/$id.jpg")

/** Unsaved Add preview: keyed by URL in cacheDir, moved to [thumbFile] on save. */
fun previewThumbFile(cacheDir: File, url: String) = File(cacheDir, "preview-${Integer.toHexString(url.hashCode())}.jpg")

/** Power-of-two decode sample that keeps the width ≥ [target]. */
fun sampleSize(width: Int, target: Int = THUMB_WIDTH): Int {
    var s = 1
    while (width / (s * 2) >= target) s *= 2
    return s
}

/** Width capped at [target], aspect kept; never upscales. */
fun scaledSize(width: Int, height: Int, target: Int = THUMB_WIDTH): Pair<Int, Int> =
    if (width <= target) width to height else target to maxOf(1, height * target / width)

private val memory by lazy {
    object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
}

/** Bumped whenever a thumbnail file is replaced, so visible [Thumb]s reload. */
private var version by mutableIntStateOf(0)

fun thumbChanged(file: File) {
    memory.remove(file.path)
    version++
}

/** Downscale [bytes] (any format BitmapFactory reads, EXIF rotation applied) to a JPEG at [file]. */
fun saveThumb(bytes: ByteArray, file: File): Boolean {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0) return false
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth) })
        ?: return false
    val (w, h) = scaledSize(decoded.width, decoded.height)
    val orientation = runCatching { ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
    val rotation = when (orientation) { 6 -> 90; 3 -> 180; 8 -> 270; else -> 0 } // gallery photos; mirrored variants are rare
    val matrix = Matrix().apply { setScale(w.toFloat() / decoded.width, h.toFloat() / decoded.height); postRotate(rotation.toFloat()) }
    val bitmap = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    file.parentFile!!.mkdirs()
    val tmp = File(file.path + ".tmp")
    tmp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }
    return tmp.renameTo(file).also { if (it) thumbChanged(file) }
}

/** Blocking: fetch [url] once and store it downscaled at [file]. */
fun downloadThumb(url: String, file: File): Boolean {
    val c = URL(url).openConnection().apply { connectTimeout = 15_000; readTimeout = 15_000 }
    return saveThumb(c.getInputStream().use { it.readBytes() }, file)
}

private suspend fun loadThumb(file: File, url: String?): ImageBitmap? = memory.get(file.path) ?: withContext(Dispatchers.IO) {
    runCatching {
        // Old recipes (only a URL) migrate here: first display downloads and persists the file.
        if (!file.exists() && url != null) downloadThumb(url, file)
        BitmapFactory.decodeFile(file.path)?.asImageBitmap()?.also { memory.put(file.path, it) }
    }.getOrNull()
}

/** Center-cropped stored thumbnail; the ruled-paper placeholder shows while loading, without photo or on error. */
@Composable
fun Thumb(file: File, url: String?, modifier: Modifier = Modifier) {
    val v = version
    val image by produceState(memory.get(file.path), file, url, v) {
        value = memory.get(file.path) ?: loadThumb(file, url)
    }
    val img = image
    if (img != null) {
        Image(img, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Placeholder(modifier)
    }
}

/** "Küchenzettel": a calm ruled card in surface tones – no letter, no emoji, no icon. */
@Composable
fun Placeholder(modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        Canvas(Modifier.fillMaxSize()) {
            val gap = Spacing.lg.toPx()
            var y = gap
            while (y < size.height) {
                drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                y += gap
            }
        }
    }
}

/** Does [file] or [url] promise a photo? (The hero then gets full height.) */
@Composable
fun hasThumb(file: File, url: String?): Boolean {
    val v = version
    return url != null || remember(file, v) { file.exists() }
}

@Composable
fun filesDir(): File = LocalContext.current.filesDir
