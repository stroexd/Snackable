package app.snackable

import android.content.Intent
import android.net.Uri
import app.snackable.data.Ingredient
import app.snackable.data.Platform
import app.snackable.data.Recipe
import app.snackable.data.withoutRecipe
import app.snackable.ui.clearStore
import app.snackable.ui.seed
import app.snackable.ui.stored
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

/**
 * Sprint 7 "Sofort speichern" (AC 2-6): the entry exists before any network work, the load fills it afterwards, a failure
 * leaves "Ohne Rezept", a killed process is resumed, the same video is never saved twice, and the share-sheet / Custom Tab
 * entries only toast. The real network never runs: the store's loader is replaced.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class QuickSaveTest {
    private val app get() = RuntimeEnvironment.getApplication() as SnackableApp
    private val store get() = app.store
    private val tiktok = "https://www.tiktok.com/@koch/video/7312345678901234567"
    private val short = "https://vm.tiktok.com/ZMabc/"
    private val shorts = "https://www.youtube.com/shorts/abc123XYZ_-"
    private val notified = mutableListOf<String>()

    private val found = Recipe(
        title = "Cremige Pasta", servings = 2, totalMinutes = 20, ingredients = listOf(Ingredient(200.0, "g", "Pasta", "200 g Pasta")),
        steps = listOf("Kochen."), tags = listOf("pasta"), sourceUrl = tiktok, platform = Platform.TIKTOK, thumbnailUrl = null, rawText = "Cremige Pasta\n200 g Pasta",
    )
    private val noRecipeFound = found.copy(title = "Nur ein Titel", ingredients = emptyList(), steps = emptyList(), servings = null, totalMinutes = null, rawText = "Nur ein Titel")

    @Before fun setUp() {
        clearStore()
        store.notify = { notified += it }
        store.loader = { Loaded(null, null) }
    }

    /** The load runs on a background thread; poll the stored file like a user reopening the library. */
    private fun until(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "not within 10 s: $what; stored = ${stored()}" }
            Thread.sleep(20)
        }
    }

    private fun settled() = stored().none { it.pending }

    @Test fun savesPlaceholderBeforeAnyNetworkWork() {
        val gate = CompletableDeferred<Loaded>()
        store.loader = { gate.await() } // the load hangs "in the network"
        assertEquals(QuickSaveResult.SAVED, store.quickSave(tiktok))
        val e = stored().single() // already on disk, load not finished
        assertEquals("TikTok-Video", e.title)
        assertEquals(tiktok, e.sourceUrl)
        assertEquals(Platform.TIKTOK, e.platform)
        assertEquals("tiktok:7312345678901234567", e.videoKey)
        assertEquals("", e.rawText)
        assertTrue(e.pending)
        assertFalse(e.withoutRecipe) // loading is not "Ohne Rezept"
        assertEquals(e, store.recipes.value!!.single()) // the UI's list is the same
        gate.complete(Loaded(null, found))
        until("load done") { settled() }
    }

    @Test fun placeholderTitlePerPlatform() {
        store.loader = { CompletableDeferred<Loaded>().await() }
        store.quickSave(shorts)
        store.quickSave("https://www.instagram.com/reel/C1abc/")
        assertEquals(listOf("Instagram-Video", "YouTube-Video"), stored().map { it.title })
    }

    @Test fun loadedRecipeReplacesPlaceholder() {
        store.loader = { Loaded(null, found) }
        store.quickSave(tiktok)
        until("recipe in place") { settled() }
        val r = stored().single()
        assertEquals("Cremige Pasta", r.title)
        assertEquals(listOf("Pasta"), r.ingredients.map { it.name })
        assertEquals(listOf("Kochen."), r.steps)
        assertEquals(2, r.servings)
        assertEquals("Cremige Pasta\n200 g Pasta", r.rawText)
        assertEquals(tiktok, r.sourceUrl) // the user's link stays
        assertEquals("tiktok:7312345678901234567", r.videoKey)
        assertFalse(r.withoutRecipe)
    }

    @Test fun failedLoadLeavesOhneRezept() {
        for (failing in listOf<suspend (String) -> Loaded>({ error("offline") }, { Loaded(null, null) })) {
            clearStore()
            val s = RecipeStore(app).apply { loader = failing; notify = { notified += it } }
            assertEquals(QuickSaveResult.SAVED, s.quickSave(shorts))
            until("gave up") { settled() }
            val r = stored().single()
            assertEquals("YouTube-Video", r.title) // nothing invented
            assertEquals(shorts, r.sourceUrl)
            assertTrue(r.withoutRecipe)
        }
    }

    @Test fun sourceWithoutRecipeKeepsItsTitleAndTextAsOhneRezept() {
        store.loader = { Loaded(null, noRecipeFound) }
        store.quickSave(tiktok)
        until("settled") { settled() }
        val r = stored().single()
        assertEquals("Nur ein Titel", r.title)
        assertEquals("Nur ein Titel", r.rawText)
        assertTrue(r.withoutRecipe)
    }

    @Test fun notAVideoSavesNothing() {
        listOf(
            "https://m.youtube.com/results?search_query=Rezept+shorts", "https://www.tiktok.com/search?q=Rezept",
            "https://www.instagram.com/explore/tags/rezept/", "https://www.tiktok.com/@koch", "https://example.com/rezept", "",
        ).forEach { assertEquals(it, QuickSaveResult.NOT_A_VIDEO, store.quickSave(it)) }
        assertEquals(emptyList<Recipe>(), stored())
        assertEquals(emptyList<Recipe>(), store.recipes.value.orEmpty())
    }

    @Test fun sameVideoInAnyFormIsSavedOnce() {
        store.loader = { Loaded(null, null) }
        assertEquals(QuickSaveResult.SAVED, store.quickSave(shorts))
        until("settled") { settled() }
        for (again in listOf("https://youtu.be/abc123XYZ_-?si=x", "https://m.youtube.com/watch?v=abc123XYZ_-", "$shorts?feature=share")) {
            assertEquals(again, QuickSaveResult.ALREADY_SAVED, store.quickSave(again))
        }
        assertEquals(1, stored().size)
    }

    @Test fun savingTwiceInARowKeepsOneEntryEvenWhileLoading() {
        store.loader = { CompletableDeferred<Loaded>().await() } // first save is still loading
        assertEquals(QuickSaveResult.SAVED, store.quickSave(shorts))
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave("https://youtu.be/abc123XYZ_-"))
        assertEquals(QuickSaveResult.SAVED, store.quickSave(short))
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave(short)) // keyless short link: same link
        assertEquals(2, stored().size)
        assertTrue(share(shorts).isFinishing)
        assertEquals("Schon gespeichert", ShadowToast.getTextOfLatestToast())
        assertEquals(2, stored().size)
    }

    @Test fun recipesSavedBeforeSprint7CountAsSaved() {
        seed(found.copy(id = 5, sourceUrl = "https://youtu.be/abc123XYZ_-", platform = Platform.YOUTUBE, videoKey = null))
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave(shorts))
        assertEquals(1, stored().size)
    }

    @Test fun shortLinkToSavedVideoIsRemovedAgainWithMessage() {
        seed(found.copy(id = 5, videoKey = "tiktok:7312345678901234567"))
        store.loader = { Loaded("tiktok:7312345678901234567", found) } // the redirect of vm.tiktok.com resolves to the saved video
        assertEquals(QuickSaveResult.SAVED, store.quickSave(short)) // unknown before resolving: saved first
        until("duplicate removed") { stored().size == 1 && settled() }
        assertEquals(5L, stored().single().id)
        assertEquals(listOf("Schon gespeichert"), notified)
    }

    @Test fun shortLinkOfANewVideoGetsItsKey() {
        store.loader = { Loaded("tiktok:99", found) }
        store.quickSave(short)
        until("settled") { settled() }
        assertEquals("tiktok:99", stored().single().videoKey)
        assertEquals(short, stored().single().sourceUrl)
        assertEquals(QuickSaveResult.ALREADY_SAVED, store.quickSave("https://www.tiktok.com/@x/video/99"))
        assertEquals(emptyList<String>(), notified)
    }

    @Test fun deletedWhileLoadingStaysDeleted() {
        val gate = CompletableDeferred<Loaded>()
        store.loader = { gate.await() }
        store.quickSave(tiktok)
        runBlockingMutate { list -> list.filterNot { it.sourceUrl == tiktok } }
        gate.complete(Loaded(null, found))
        Thread.sleep(300)
        assertEquals(emptyList<Recipe>(), stored())
    }

    private fun runBlockingMutate(t: (List<Recipe>) -> List<Recipe>) = kotlinx.coroutines.runBlocking { store.mutate(t) }

    // ---------- process death ----------

    @Test fun pendingEntriesAreLoadedAgainAfterProcessDeath() {
        val gate = CompletableDeferred<Loaded>()
        store.loader = { gate.await() } // never finishes: the process dies
        store.quickSave(tiktok)
        assertTrue(stored().single().pending)
        val calls = mutableListOf<String>()
        val restarted = RecipeStore(app).apply { loader = { calls += it; Loaded(null, found) }; notify = { notified += it } } // new process, same file
        restarted.resumePending()
        until("resumed") { settled() }
        assertEquals(listOf(tiktok), calls)
        assertEquals("Cremige Pasta", stored().single().title)
        assertEquals("Cremige Pasta", restarted.recipes.value!!.single().title)
    }

    @Test fun resumeHappensOnceAndNotForFinishedEntries() {
        seed(found.copy(id = 1), found.copy(id = 2, pending = true, loadAttempts = 1))
        val calls = mutableListOf<Long>()
        val s = RecipeStore(app).apply { loader = { calls += 2; Loaded(null, noRecipeFound) } }
        s.resumePending()
        s.resumePending()
        until("resumed") { settled() }
        assertEquals(listOf(2L), calls)
        assertEquals("Cremige Pasta", stored().first { it.id == 1L }.title)
    }

    @Test fun givesUpAfterTwoInterruptedLoads() {
        seed(found.copy(id = 7, title = "YouTube-Video", ingredients = emptyList(), steps = emptyList(), pending = true, loadAttempts = MAX_LOAD_ATTEMPTS))
        val calls = mutableListOf<String>()
        val s = RecipeStore(app).apply { loader = { calls += it; Loaded(null, found) } }
        s.resumePending()
        val r = stored().single() // no waiting needed: nothing is loaded again
        assertFalse(r.pending)
        assertTrue(r.withoutRecipe)
        Thread.sleep(200)
        assertEquals(emptyList<String>(), calls)
    }

    @Test fun countsEachInterruptedLoad() {
        store.loader = { CompletableDeferred<Loaded>().await() }
        store.quickSave(tiktok)
        assertEquals(1, stored().single().loadAttempts)
        RecipeStore(app).apply { loader = { CompletableDeferred<Loaded>().await() } }.resumePending() // second process also dies
        assertEquals(2, stored().single().loadAttempts)
        assertTrue(stored().single().pending)
        RecipeStore(app).apply { loader = { error("not called") } }.resumePending() // third start: enough
        assertFalse(stored().single().pending)
    }

    // ---------- entries ----------

    private fun share(text: String?): android.app.Activity {
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
        if (text != null) intent.putExtra(Intent.EXTRA_TEXT, text)
        return Robolectric.buildActivity(ShareActivity::class.java, intent).create().get()
    }

    @Test fun shareSavesWithToastAndShowsNothing() {
        val a = share("Schau mal 😍 $short lecker!")
        assertTrue(a.isFinishing)
        assertEquals("In Snackable gespeichert", ShadowToast.getTextOfLatestToast())
        assertEquals(short, stored().single().sourceUrl) // only the link of the text
        until("settled") { settled() }
        assertEquals(null, org.robolectric.Shadows.shadowOf(app).nextStartedActivity) // no screen of Snackable
    }

    @Test fun shareAgainSaysSchonGespeichert() {
        assertTrue(share(shorts).isFinishing)
        until("settled") { settled() }
        assertTrue(share("Nochmal: https://youtu.be/abc123XYZ_-").isFinishing)
        assertEquals("Schon gespeichert", ShadowToast.getTextOfLatestToast())
        assertEquals(1, stored().size)
    }

    @Test fun shareWithoutSupportedLinkSaysSo() {
        for (text in listOf("https://www.tiktok.com/search?q=Rezept", "kein Link", null)) {
            assertTrue(share(text).isFinishing)
            assertEquals("Kein Video von TikTok, Instagram oder YouTube", ShadowToast.getTextOfLatestToast())
        }
        assertEquals(emptyList<Recipe>(), stored())
    }

    @Test fun customTabButtonSavesTheCurrentUrl() {
        SaveReceiver().onReceive(app, Intent().setData(Uri.parse("$tiktok?is_from_webapp=1")))
        assertEquals("In Snackable gespeichert", ShadowToast.getTextOfLatestToast())
        assertEquals("tiktok:7312345678901234567", stored().single().videoKey)
        SaveReceiver().onReceive(app, Intent().setData(Uri.parse(tiktok)))
        assertEquals("Schon gespeichert", ShadowToast.getTextOfLatestToast())
        SaveReceiver().onReceive(app, Intent().setData(Uri.parse("https://www.tiktok.com/search?q=Rezept")))
        assertEquals("Öffne zuerst ein Video", ShadowToast.getTextOfLatestToast())
        SaveReceiver().onReceive(app, Intent())
        assertEquals("Öffne zuerst ein Video", ShadowToast.getTextOfLatestToast())
        assertEquals(1, stored().size)
        assertNotNull(saveRecipePendingIntent(app))
    }

    @Test fun onlyTheTrampolineTakesShares() {
        val pm = app.packageManager
        val targets = pm.queryIntentActivities(Intent(Intent.ACTION_SEND).setType("text/plain"), 0).map { it.activityInfo.name }
        assertEquals(listOf("app.snackable.ShareActivity"), targets)
        val receiver = pm.getReceiverInfo(android.content.ComponentName(app, SaveReceiver::class.java), 0)
        assertFalse(receiver.exported)
        val share = pm.getActivityInfo(android.content.ComponentName(app, ShareActivity::class.java), 0)
        assertTrue(share.flags and android.content.pm.ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0)
        assertTrue(share.taskAffinity.isNullOrEmpty()) // Robolectric reads android:taskAffinity="" as null
    }
}
