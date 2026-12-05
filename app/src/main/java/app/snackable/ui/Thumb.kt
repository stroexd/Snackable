package app.snackable.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// Tiny thumbnail loader instead of an image library: memory LRU → disk file in cacheDir → network.
// shortcut: disk cache is unbounded (Android clears cacheDir under storage pressure); add trimming if it grows.

private const val TARGET_PX = 720 // enough for a 280dp hero on xxhdpi after center-crop

private val memory = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

private suspend fun loadThumb(cacheDir: File, url: String): ImageBitmap? = memory.get(url) ?: withContext(Dispatchers.IO) {
    runCatching {
        val name = MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        val file = File(cacheDir, "thumbs/$name")
        if (!file.exists()) {
            file.parentFile!!.mkdirs()
            val tmp = File(file.path + ".tmp")
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 15_000
            try {
                c.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            } finally {
                c.disconnect()
            }
            tmp.renameTo(file)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= TARGET_PX) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
        BitmapFactory.decodeFile(file.path, opts)?.asImageBitmap()?.also { memory.put(url, it) }
    }.getOrNull()
}

/** Center-cropped remote image; [placeholder] shows while loading, without URL or on error. */
@Composable
fun Thumb(url: String?, modifier: Modifier = Modifier, placeholder: @Composable () -> Unit = {}) {
    val cacheDir = LocalContext.current.cacheDir
    val image by produceState(url?.let { memory.get(it) }, url) {
        if (value == null && url != null) value = loadThumb(cacheDir, url)
    }
    val img = image
    if (img != null) {
        Image(img, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) { placeholder() }
    }
}
