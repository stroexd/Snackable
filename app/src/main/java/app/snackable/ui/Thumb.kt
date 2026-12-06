package app.snackable.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Build
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

// Tiny thumbnail store instead of an image library: memory LRU → filesDir/thumbs/<id>.webp → network once.
// Remote thumbnail URLs (TikTok/Instagram CDNs) expire, so the file is the photo; the URL is only used to fetch it.
//
// As big as needed, as small as possible: every photo in the app is shown as a round sticker (center crop), so only the
// centered square is kept. 720 px: the largest sticker (hero, 232 dp) is ~700 px on a 3x screen. WebP instead of JPEG:
// about a third smaller at the same look. A 9:16 video frame went from ~120 KB (720 × 1280 JPEG) to ~50 KB.
const val THUMB_SIDE = 720
private const val THUMB_QUALITY = 80

fun thumbFile(filesDir: File, id: Long) = File(filesDir, "thumbs/$id.webp")

/** Until Dec 2026 thumbnails were full-frame JPEGs (480, then 720 px wide); converted on first display. */
private fun legacyThumbFile(file: File) = File(file.path.removeSuffix(".webp") + ".jpg")

/** Unsaved Add preview: keyed by URL in cacheDir, moved to [thumbFile] on save. */
fun previewThumbFile(cacheDir: File, url: String) = File(cacheDir, "preview-${Integer.toHexString(url.hashCode())}.webp")

/** Throwaway photo files (unsaved previews, discarded edits, camera originals): removed at app start. */
fun clearPhotoScratch(cacheDir: File) {
    cacheDir.listFiles { f -> f.name.startsWith("preview-") || f.name.startsWith("pending.") }?.forEach { it.delete() }
    File(cacheDir, "camera").listFiles()?.forEach { it.delete() }
}

/** Power-of-two decode sample that keeps the short side ≥ [target]. */
fun sampleSize(shortSide: Int, target: Int = THUMB_SIDE): Int {
    var s = 1
    while (shortSide / (s * 2) >= target) s *= 2
    return s
}

/** Side of the stored square: the image's short side, capped at [target]; never upscales. */
fun squareSide(width: Int, height: Int, target: Int = THUMB_SIDE): Int = minOf(width, height, target)

private val memory by lazy {
    // An eighth of the heap (the usual share for an image cache): ~64 MB on a current phone ≈ 30 decoded thumbnails.
    object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
}

/** Bumped whenever a thumbnail file is replaced, so visible [Thumb]s reload. */
private var version by mutableIntStateOf(0)

fun thumbChanged(file: File) {
    memory.remove(file.path)
    version++
}

/**
 * Center square of [bytes] (any format BitmapFactory reads, EXIF rotation applied), at most [THUMB_SIDE] px, as WebP at
 * [file]. Re-encoding also drops all metadata, so a camera photo's location never ends up in the app's storage.
 */
fun saveThumb(bytes: ByteArray, file: File): Boolean {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
    val decoded = BitmapFactory.decodeByteArray(
        bytes, 0, bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize(minOf(bounds.outWidth, bounds.outHeight)) },
    ) ?: return false
    val crop = minOf(decoded.width, decoded.height)
    val side = squareSide(decoded.width, decoded.height)
    val orientation = runCatching { ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)
    val rotation = when (orientation) { 6 -> 90; 3 -> 180; 8 -> 270; else -> 0 } // camera/gallery photos; mirrored variants are rare
    val matrix = Matrix().apply { setScale(side.toFloat() / crop, side.toFloat() / crop); postRotate(rotation.toFloat()) }
    val bitmap = Bitmap.createBitmap(decoded, (decoded.width - crop) / 2, (decoded.height - crop) / 2, crop, crop, matrix, true)
    file.parentFile!!.mkdirs()
    val tmp = File(file.path + ".tmp")
    tmp.outputStream().use { bitmap.compress(webp, THUMB_QUALITY, it) }
    return tmp.renameTo(file).also { if (it) thumbChanged(file) }
}

@Suppress("DEPRECATION") // before API 30 plain WEBP is lossy for quality < 100, which is what we want
private val webp = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

/**
 * Where to fetch a thumbnail from, best first. YouTube's thumbnail for a Short is a 16:9 frame with the portrait
 * video pillarboxed in a narrow middle strip; `oardefault` is the original 9:16 picture (1080 × 1920). It exists only
 * for Shorts (404 otherwise), so it is tried first and the given URL is the fallback.
 */
fun thumbCandidates(url: String): List<String> {
    val id = Regex("""^https://i\.ytimg\.com/vi(?:_webp)?/([\w-]{11})/""").find(url)?.groupValues?.get(1)
    return listOfNotNull(id?.let { "https://i.ytimg.com/vi/$it/oardefault.jpg" }, url).distinct()
}

/** Blocking: fetch the best available picture for [url] and store it downscaled at [file]. */
fun downloadThumb(url: String, file: File): Boolean = thumbCandidates(url).any { candidate ->
    runCatching {
        val c = URL(candidate).openConnection().apply { connectTimeout = 15_000; readTimeout = 15_000 }
        saveThumb(c.getInputStream().use { it.readBytes() }, file)
    }.getOrDefault(false)
}

private fun storedWidth(file: File): Int =
    BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(file.path, it) }.outWidth

private suspend fun loadThumb(file: File, url: String?): ImageBitmap? = memory.get(file.path) ?: withContext(Dispatchers.IO) {
    runCatching {
        if (!file.exists()) {
            val legacy = legacyThumbFile(file)
            if (legacy.exists()) {
                // Old 480-px files get one try at a sharper source; otherwise (and for 720-px ones) convert locally.
                if (url == null || storedWidth(legacy) >= THUMB_SIDE || !downloadThumb(url, file)) saveThumb(legacy.readBytes(), file)
                if (file.exists()) legacy.delete()
            } else if (url != null) {
                downloadThumb(url, file) // old recipes with only a URL migrate here
            }
        }
        BitmapFactory.decodeFile(file.path)?.asImageBitmap()?.also { memory.put(file.path, it) }
    }.getOrNull()
}

/** Center-cropped stored thumbnail; the placeholder shows while loading, without photo or on error. */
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

/** Loading / no photo: a calm surface tone – no letter, no emoji, no icon. */
@Composable
fun Placeholder(modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest))
}

/** Does [file] or [url] promise a photo? (The hero then gets full height.) */
@Composable
fun hasThumb(file: File, url: String?): Boolean {
    val v = version
    return url != null || remember(file, v) { file.exists() || legacyThumbFile(file).exists() }
}

@Composable
fun filesDir(): File = LocalContext.current.filesDir
