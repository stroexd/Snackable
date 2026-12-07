package app.snackable

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Looper
import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.fillFrom
import app.snackable.data.withoutRecipe
import app.snackable.ui.clearStore
import app.snackable.ui.seed
import app.snackable.ui.store as storeFile
import app.snackable.ui.stored
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Ignore
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * TEST Sprint 7: what QuickSaveTest leaves open. The Custom Tab entry as Chrome really uses it (a mutable broadcast
 * PendingIntent, Auflage A2), every video form of Auflage A1, an unchanged library on "Schon gespeichert" (AC 5),
 * concurrent writers, a load that arrives after the user changed the entry, and recipe files from Sprint 6.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class QuickSaveRobustnessTest {
    private val app get() = RuntimeEnvironment.getApplication() as SnackableApp
    private val store get() = app.store
    private val tiktok = "https://www.tiktok.com/@koch/video/7312345678901234567"
    private val shorts = "https://www.youtube.com/shorts/abc123XYZ_-"

    private val found = Recipe(
        title = "Cremige Pasta", servings = 2, totalMinutes = 20, ingredients = listOf(Ingredient(200.0, "g", "Pasta", "200 g Pasta")),
        steps = listOf("Kochen."), tags = listOf("pasta"), sourceUrl = tiktok, platform = Platform.TIKTOK, thumbnailUrl = null, rawText = "Cremige Pasta\n200 g Pasta",
    )

    @Before fun setUp() {
        clearStore()
        store.notify = {}
        store.loader = { Loaded(null, null) }
    }

    private fun until(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "not within 10 s: $what; stored = ${stored()}" }
            Thread.sleep(20)
        }
    }

    private fun settled() = stored().none { it.pending }
    private fun mutate(t: (List<Recipe>) -> List<Recipe>) = runBlocking { assertTrue(store.mutate(t)) }

    // ---------- Custom Tab entry (AC 2, Auflage A2) ----------

    @Test fun saveButtonIsAnExplicitMutableBroadcastNotAnActivity() {
        val s = shadowOf(saveRecipePendingIntent(app))
        assertTrue("must be a broadcast: an activity would bring Snackable to the front and close the tab", s.isBroadcast)
        assertFalse(s.isActivity)
        assertFalse("Chrome must be able to fill in the current URL", s.isImmutable)
        assertTrue(s.flags and PendingIntent.FLAG_MUTABLE != 0)
        assertEquals(ComponentName(app, SaveReceiver::class.java), s.savedIntent.component) // explicit: only Snackable's receiver
        assertNull(s.savedIntent.data) // the URL comes from Chrome, never baked in
    }

    /** What Chrome does on a tap: send the PendingIntent with the page URL filled in as data. Only a toast, no screen. */
    @Test fun chromeSendingThePendingIntentSavesTheVisibleVideoWithoutAScreen() {
        val tapped = "$tiktok?is_from_webapp=1"
        saveRecipePendingIntent(app).send(app, 0, Intent().setData(Uri.parse(tapped)))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("In Snackable gespeichert", ShadowToast.getTextOfLatestToast())
        assertEquals(tapped, stored().single().sourceUrl)
        assertNull("no activity of Snackable may start: the tab stays open", shadowOf(app).nextStartedActivity)
    }

    // ---------- Auflage A1: "ist ein Video" = detectPlatform ----------

    @Test fun everyLinkFormOfA1IsSaved() {
        store.loader = { CompletableDeferred<Loaded>().await() }
        val videos = listOf(
            "https://m.youtube.com/watch?v=aaaaaaaaaaa", "https://www.youtube.com/shorts/bbbbbbbbbbb", "https://youtu.be/ccccccccccc",
            "https://www.tiktok.com/@koch/video/1111", "https://vm.tiktok.com/ZMa/", "https://vt.tiktok.com/ZSb/",
            "https://www.instagram.com/p/Pabc/", "https://www.instagram.com/reel/Rabc/", "https://www.instagram.com/reels/Sabc/",
        )
        for (v in videos) {
            SaveReceiver().onReceive(app, Intent().setData(Uri.parse(v)))
            assertEquals(v, "In Snackable gespeichert", ShadowToast.getTextOfLatestToast())
        }
        assertEquals(videos.reversed(), stored().map { it.sourceUrl })
        assertTrue(stored().all { it.pending })
    }

    // ---------- AC 5: "Schon gespeichert" leaves the library as it was ----------

    @Test fun alreadySavedChangesNeitherFileNorList() {
        seed(found.copy(id = 4, favorite = true, videoKey = "tiktok:7312345678901234567"))
        store.ensureLoaded()
        val fileBefore = storeFile.readText()
        val listBefore = store.recipes.value
        for (again in listOf(tiktok, "https://www.tiktok.com/@other/video/7312345678901234567?lang=de")) {
            SaveReceiver().onReceive(app, Intent().setData(Uri.parse(again)))
            assertEquals("Schon gespeichert", ShadowToast.getTextOfLatestToast())
        }
        assertEquals(fileBefore, storeFile.readText())
        assertTrue(listBefore === store.recipes.value)
    }

    // ---------- concurrency ----------

    private fun <T> inParallel(n: Int, block: (Int) -> T): List<T> {
        val pool = Executors.newFixedThreadPool(n)
        val start = CountDownLatch(1)
        val futures = (0 until n).map { i -> pool.submit<T> { start.await(); block(i) } }
        start.countDown()
        return futures.map { it.get(20, TimeUnit.SECONDS) }.also { pool.shutdown() }
    }

    @Test fun twentyParallelSavesLoseNothingAndShareNoId() {
        store.loader = { delay((5L..40L).random()); Loaded(null, null) } // loads finish while other saves still write
        val urls = (1..20).map { "https://www.tiktok.com/@k/video/${9000 + it}" }
        assertEquals(List(20) { QuickSaveResult.SAVED }, inParallel(20) { store.quickSave(urls[it]) })
        until("all loads done") { settled() }
        val onDisk = stored()
        assertEquals(urls.toSet(), onDisk.map { it.sourceUrl }.toSet())
        assertEquals(20, onDisk.map { it.id }.toSet().size)
        assertEquals(onDisk.toSet(), store.recipes.value!!.toSet()) // the file holds what the UI shows
    }

    @Test fun theSameVideoTwentyTimesAtOnceIsSavedOnce() {
        val results = inParallel(20) { store.quickSave(if (it % 2 == 0) shorts else "https://youtu.be/abc123XYZ_-") }
        assertEquals(1, results.count { it == QuickSaveResult.SAVED })
        assertEquals(19, results.count { it == QuickSaveResult.ALREADY_SAVED })
        until("settled") { settled() }
        assertEquals(1, stored().size)
    }

    /** Quick saves (receiver threads), "Rezept hinzufügen" and favourite taps all at once: every change survives. */
    @Test fun parallelSavesAddsAndFavouritesAllSurvive() {
        seed(*(1L..10L).map { found.copy(id = it, sourceUrl = "https://www.tiktok.com/@a/video/$it", videoKey = "tiktok:$it") }.toTypedArray())
        store.loader = { delay((5L..40L).random()); Loaded(null, found) }
        runBlocking(Dispatchers.IO) {
            val saves = (1..20).map { i -> async { store.quickSave("https://www.instagram.com/reel/R$i/") } }
            val adds = (1..5).map { i -> async { store.add(found.copy(title = "Neu $i", sourceUrl = "https://youtu.be/addaddadd0$i")) } }
            val favs = (1L..10L).map { id -> async { store.mutate { l -> l.map { if (it.id == id) it.copy(favorite = true) else it } } } }
            assertTrue(saves.awaitAll().all { it == QuickSaveResult.SAVED })
            assertEquals(5, adds.awaitAll().toSet().size)
            assertTrue(favs.awaitAll().all { it })
        }
        until("settled") { settled() }
        val all = stored()
        assertEquals(35, all.size)
        assertEquals(35, all.map { it.id }.toSet().size)
        assertTrue(all.filter { it.id <= 10 }.all { it.favorite })
        assertEquals((1..5).map { "Neu $it" }.toSet(), all.map { it.title }.filter { it.startsWith("Neu") }.toSet())
        assertEquals(all.toSet(), store.recipes.value!!.toSet())
    }

    // ---------- a late load never overwrites the user (Freigabe Nr. 6/7) ----------

    @Test fun lateLoadKeepsFavouriteTitleAndPastedRecipe() {
        val gate = CompletableDeferred<Loaded>()
        store.loader = { gate.await() }
        store.quickSave(tiktok)
        val id = stored().single().id
        val pasted = found.copy(ingredients = listOf(Ingredient(1.0, "", "Ei", "1 Ei")), steps = listOf("Braten."), servings = null, totalMinutes = null)
        mutate { l -> l.map { if (it.id == id) fillFrom(it, pasted, "1 Ei\nBraten.").copy(favorite = true, title = "Mein Ei") else it } }
        gate.complete(Loaded("tiktok:7312345678901234567", found))
        until("settled") { settled() }
        val r = stored().single()
        assertTrue(r.favorite)
        assertEquals("Mein Ei", r.title)
        assertEquals(listOf("Ei"), r.ingredients.map { it.name })
        assertEquals(listOf("Braten."), r.steps)
        assertTrue(r.rawText.contains("1 Ei\nBraten.") && r.rawText.contains("Cremige Pasta\n200 g Pasta")) // both texts kept
        assertEquals(store.recipes.value!!.single(), r)
    }

    @Test fun favouriteTappedWhileLoadingSurvivesAFailedLoad() {
        val gate = CompletableDeferred<Loaded>()
        store.loader = { gate.await() }
        store.quickSave(shorts)
        mutate { l -> l.map { it.copy(favorite = true) } }
        gate.complete(Loaded(null, null))
        until("settled") { settled() }
        assertTrue(stored().single().favorite)
        assertTrue(stored().single().withoutRecipe)
    }

    /**
     * BUG (TEST Sprint 7, Schwere mittel): ids are max+1, so after deleting the newest entry while it loads, the next save
     * gets the same id. The first load's finish() then finds the *new* entry under "its" id and fills it with the old
     * video's recipe (and downloads the old thumbnail to thumbs/<id>); the new entry stops being "lädt" too early, its own
     * load later only fills what is still empty. Repro: quick save A → delete A while loading → quick save B → A's load ends.
     */
    @Ignore("BUG Sprint 7: id reuse after delete lets an old load write into the next saved entry; see KDoc, fix in RecipeStore (e.g. never reuse ids or match on sourceUrl in finish)")
    @Test fun loadOfADeletedEntryNeverLandsInTheNextOne() {
        val gates = mapOf(tiktok to CompletableDeferred<Loaded>(), shorts to CompletableDeferred())
        store.loader = { gates.getValue(it).await() }
        store.quickSave(tiktok)
        mutate { l -> l.filterNot { it.sourceUrl == tiktok } } // user deletes the loading entry
        store.quickSave(shorts)
        gates.getValue(tiktok).complete(Loaded("tiktok:7312345678901234567", found)) // the old load arrives
        Thread.sleep(300)
        val b = stored().single()
        assertEquals(shorts, b.sourceUrl)
        assertEquals("YouTube-Video", b.title)
        assertTrue("B is still loading its own video", b.pending)
        assertEquals(emptyList<String>(), b.steps)
        gates.getValue(shorts).complete(Loaded(null, null))
        until("settled") { settled() }
        assertTrue(stored().single().withoutRecipe)
    }

    // ---------- files from Sprint 6 ----------

    /** Written by the Sprint-6 app (toJson of e886605): no videoKey, pending, loadAttempts. */
    private val sprint6File = """[
        {"id":2,"title":"Linsen-Dal","servings":4,"totalMinutes":30,"ingredients":[{"amount":200,"unit":"g","name":"rote Linsen","sourceLine":"200 g rote Linsen"}],
         "steps":["Kochen."],"tags":["lecker"],"sourceUrl":"https://youtu.be/abc123XYZ_-?si=x","platform":"YOUTUBE","thumbnailUrl":null,
         "rawText":"Linsen-Dal\n200 g rote Linsen","favorite":true,"createdAt":2,"websiteUrl":"https://example.com/dal"},
        {"id":1,"title":"Erdnuss","servings":null,"totalMinutes":null,"ingredients":[],"steps":[],"tags":[],
         "sourceUrl":"https://www.instagram.com/reel/C1abc/","platform":"INSTAGRAM","thumbnailUrl":"https://cdn.example.com/e.jpg","rawText":"x","favorite":false,"createdAt":1,"websiteUrl":null}
    ]"""

    @Test fun sprint6FileLoadsKeepsEverythingAndCountsAsSaved() {
        storeFile.writeText(sprint6File)
        store.reloadFromFile()
        val list = store.ensureLoaded()
        assertEquals(listOf(2L, 1L), list.map { it.id })
        val dal = list[0]
        assertEquals(Recipe(
            id = 2, title = "Linsen-Dal", servings = 4, totalMinutes = 30, ingredients = listOf(Ingredient(200.0, "g", "rote Linsen", "200 g rote Linsen")),
            steps = listOf("Kochen."), tags = listOf("lecker"), sourceUrl = "https://youtu.be/abc123XYZ_-?si=x", platform = Platform.YOUTUBE, thumbnailUrl = null,
            rawText = "Linsen-Dal\n200 g rote Linsen", favorite = true, createdAt = 2, websiteUrl = "https://example.com/dal",
        ), dal)
        assertFalse(list.any { it.pending })
        assertTrue(list[1].withoutRecipe) // old entry without anything gets the mark
        assertFalse(dal.withoutRecipe)
        // Old recipes take part in "Schon gespeichert" (keys derived from their links) …
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave(shorts))
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave("https://www.instagram.com/p/C1abc/"))
        // … and are written back unchanged next to a new entry; nothing old is resumed or reloaded.
        val calls = mutableListOf<String>()
        store.loader = { calls += it; Loaded(null, null) }
        assertEquals(QuickSaveResult.SAVED, store.quickSave(tiktok))
        until("settled") { settled() }
        assertEquals(listOf(tiktok), calls)
        assertEquals(list, stored().drop(1))
    }
}
