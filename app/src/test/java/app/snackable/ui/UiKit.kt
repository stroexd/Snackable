package app.snackable.ui

import android.content.Intent
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import app.snackable.MainActivity
import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.loadRecipes
import app.snackable.data.saveRecipes
import org.robolectric.RuntimeEnvironment
import java.io.File

// Shared bits for the Robolectric GUI and screenshot tests: seed the real store, launch the real activity.

val store get() = File(RuntimeEnvironment.getApplication().filesDir, "recipes.json")
fun seed(vararg recipes: Recipe) {
    saveRecipes(store, recipes.toList())
    (RuntimeEnvironment.getApplication() as app.snackable.SnackableApp).store.reloadFromFile() // the process-wide store caches the list
}
fun stored() = loadRecipes(store)

/** A stand-in food photo (warm board + tomatoes) stored the way the app stores thumbnails. */
fun seedPhoto(id: Long) {
    val bmp = android.graphics.Bitmap.createBitmap(960, 1200, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(0xFF8A5A3B.toInt())
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    p.color = 0xFFF3E9D2.toInt(); c.drawCircle(480f, 640f, 380f, p)
    p.color = 0xFFC8321E.toInt()
    listOf(330f to 520f, 600f to 480f, 470f to 760f, 680f to 700f, 300f to 760f).forEach { (x, y) -> c.drawCircle(x, y, 80f, p) }
    p.color = 0xFF3F7A3A.toInt(); c.drawCircle(560f, 600f, 40f, p)
    val bytes = java.io.ByteArrayOutputStream().also { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    saveThumb(bytes, thumbFile(RuntimeEnvironment.getApplication().filesDir, id))
}

val launched = mutableListOf<ActivityScenario<MainActivity>>()

fun launch(intent: Intent? = null): ActivityScenario<MainActivity> {
    warmUpNativeGraphics()
    // Robolectric makes a new Application per test, but lifecycle caches the first one in a static factory,
    // so later tests' ViewModels would read/write the first test's filesDir.
    ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply { isAccessible = true }.set(null, null)
    return (if (intent == null) ActivityScenario.launch(MainActivity::class.java) else ActivityScenario.launch<MainActivity>(intent)).also { launched += it }
}

/**
 * Robolectric's native graphics have two one-time JNI setups that must run on the test thread, never first on the app's
 * IO thread (Thumb.kt decodes thumbnails there): loading the runtime (first Bitmap), and JniConstants' class lookup
 * (java/io/FileDescriptor … java/nio/FloatBuffer), which the first BitmapFactory.decodeFile triggers (FileDescriptor
 * path; found with gdb on SDK 36). If a background thread runs that lookup, it can fail and abort the whole test JVM
 * on CI ("F JniConstants: Class not found: java/nio/FloatBuffer"). Sprint 3's fix only covered the first setup.
 * Called from clearStore() (every native-graphics test class's @Before) and launch().
 */
fun warmUpNativeGraphics() {
    val png = File(RuntimeEnvironment.getApplication().cacheDir, "jni-warmup.png")
    png.outputStream().use {
        android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
            .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
    }
    android.graphics.BitmapFactory.decodeFile(png.path)
    png.delete()
}

/** Call from @Before: Robolectric keeps filesDir between tests of one run. Also warms up native graphics. */
fun clearStore() {
    warmUpNativeGraphics()
    store.delete()
    (RuntimeEnvironment.getApplication() as app.snackable.SnackableApp).store.reloadFromFile()
    File(RuntimeEnvironment.getApplication().filesDir, "thumbs").deleteRecursively()
}

/** Call from @After: a scenario left open keeps its compose root, and the next test would talk to it. */
fun closeAll() {
    launched.forEach { it.close() }
    launched.clear()
}

/** Every fetch fails fast with ConnectException ("Keine Internetverbindung."), never touches the real network. */
fun offline() {
    System.setProperty("https.proxyHost", "127.0.0.1")
    System.setProperty("https.proxyPort", "1")
    System.setProperty("http.nonProxyHosts", "")
}

/** Like waitUntil, but idles the main looper between polls so IO-dispatched work can post its result back. */
fun ComposeTestRule.eventually(condition: () -> Boolean) {
    val end = System.currentTimeMillis() + 10_000
    while (true) {
        waitForIdle()
        if (condition()) return
        check(System.currentTimeMillis() < end) { "condition not met within 10 s\n" + onRoot().printToString() }
        Thread.sleep(20)
    }
}

fun ComposeTestRule.waitForText(text: String) = eventually { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

private fun recipe(id: Long, title: String, servings: Int?, minutes: Int?, platform: Platform, ingredients: List<Ingredient>, steps: List<String>) =
    Recipe(id, title, servings, minutes, ingredients, steps, listOf("lecker"), "https://vm.tiktok.com/ZM$id/", platform, null, "Rohtext $title", createdAt = id)

val feta = recipe(
    3, "Cremige Feta-Pasta", 2, 25, Platform.TIKTOK,
    listOf(Ingredient(200.0, "g", "Pasta", "- 200g Pasta"), Ingredient(100.0, "g", "Feta", "- 100g Feta 🧀"), Ingredient(1.5, "EL", "Olivenöl"), Ingredient(null, "", "Salz")),
    listOf("Feta und Tomaten in eine Form geben.", "25 Minuten bei 200 °C backen.", "Mit der Pasta mischen und servieren."),
)
val dal = recipe(2, "Linsen-Dal", 4, 30, Platform.YOUTUBE, listOf(Ingredient(200.0, "g", "rote Linsen")), listOf("Kochen."))
val nudeln = recipe(1, "Knoblauch-Nudeln", null, null, Platform.INSTAGRAM, listOf(Ingredient(250.0, "g", "Spaghetti")), listOf("Kochen."))
