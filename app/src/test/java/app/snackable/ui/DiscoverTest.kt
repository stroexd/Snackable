package app.snackable.ui

import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.Bundle
import android.util.SparseArray
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.snackable.COLOR_SCHEME_DARK
import app.snackable.COLOR_SCHEME_LIGHT
import app.snackable.EXTRA_ACTION_BUTTON_BUNDLE
import app.snackable.EXTRA_COLOR_SCHEME_PARAMS
import app.snackable.EXTRA_ENABLE_URLBAR_HIDING
import app.snackable.EXTRA_MENU_ITEMS
import app.snackable.EXTRA_NAVIGATION_BAR_COLOR
import app.snackable.EXTRA_SESSION
import app.snackable.EXTRA_TINT_ACTION_BUTTON
import app.snackable.EXTRA_TITLE_VISIBILITY_STATE
import app.snackable.EXTRA_TOOLBAR_COLOR
import app.snackable.KEY_DESCRIPTION
import app.snackable.KEY_ICON
import app.snackable.KEY_MENU_ITEM_TITLE
import app.snackable.KEY_PENDING_INTENT
import app.snackable.SHOW_PAGE_TITLE
import app.snackable.browserProbe
import app.snackable.tabServiceProbe
import app.snackable.ui.theme.DarkColors
import app.snackable.ui.theme.LightColors
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class DiscoverTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() = clearStore()
    @After fun tearDown() = closeAll()

    private val browser = "com.test.browser"

    /** A browser that also offers a Custom Tabs service (what CustomTabsClient.getPackageName looks for). */
    private fun installCustomTabBrowser() {
        val pm = shadowOf(RuntimeEnvironment.getApplication().packageManager)
        pm.addResolveInfoForIntent(browserProbe(), ResolveInfo().apply { activityInfo = ActivityInfo().apply { packageName = browser; name = "Main" } })
        pm.addResolveInfoForIntent(tabServiceProbe(browser), ResolveInfo().apply { serviceInfo = ServiceInfo().apply { packageName = browser; name = "Svc" } })
    }

    private fun openDiscover() {
        launch()
        rule.waitForText("Noch keine Rezepte")
        rule.onNodeWithText("Entdecken").performClick()
        rule.waitForText("So geht’s")
    }

    private fun tapAndGetIntent(label: String): Intent {
        rule.onNodeWithText(label).performClick()
        rule.waitForIdle()
        var started: Intent? = null
        launched.last().onActivity { started = shadowOf(it).nextStartedActivity }
        return started!!
    }

    @Test fun tiktokOpensCustomTabInTheBrowserNotTheApp() {
        installCustomTabBrowser()
        openDiscover()
        val i = tapAndGetIntent("Auf TikTok suchen")
        assertEquals(Intent.ACTION_VIEW, i.action)
        assertEquals("https://www.tiktok.com/search?q=Rezept", i.dataString)
        assertEquals(browser, i.`package`) // a package on the intent: no app link, so no TikTok app
        assertTrue(i.hasExtra(EXTRA_SESSION)) // marks it as a Custom Tab, null binder
        assertNull(i.extras!!.getBinder(EXTRA_SESSION))
        assertEquals(SHOW_PAGE_TITLE, i.getIntExtra(EXTRA_TITLE_VISIBILITY_STATE, -1))
        assertFalse(i.getBooleanExtra(EXTRA_ENABLE_URLBAR_HIDING, true))
        assertTrue(i.getBooleanExtra(EXTRA_TINT_ACTION_BUTTON, false))

        // Action button: icon bitmap 24 dp at xhdpi (48 px), description, pending intent.
        val button = i.getBundleExtra(EXTRA_ACTION_BUTTON_BUNDLE)!!
        assertEquals("Rezept speichern", button.getString(KEY_DESCRIPTION))
        val icon = button.getParcelable(KEY_ICON, Bitmap::class.java)!!
        assertEquals(48, icon.width)
        assertNotNull(button.getParcelable(KEY_PENDING_INTENT, PendingIntent::class.java))

        // Menu entry with the same label and pending intent (Auflage A3).
        val menu = i.getParcelableArrayListExtra(EXTRA_MENU_ITEMS, Bundle::class.java)!!
        assertEquals(1, menu.size)
        assertEquals("Rezept speichern", menu[0].getString(KEY_MENU_ITEM_TITLE))
        assertEquals(button.getParcelable(KEY_PENDING_INTENT, PendingIntent::class.java), menu[0].getParcelable(KEY_PENDING_INTENT, PendingIntent::class.java))

        // Toolbar = surface per colour scheme.
        val params: SparseArray<Bundle> = i.extras!!.getSparseParcelableArray(EXTRA_COLOR_SCHEME_PARAMS, Bundle::class.java)!!
        assertEquals(LightColors.surface.toArgb(), params[COLOR_SCHEME_LIGHT].getInt(EXTRA_TOOLBAR_COLOR))
        assertEquals(DarkColors.surface.toArgb(), params[COLOR_SCHEME_DARK].getInt(EXTRA_TOOLBAR_COLOR))
        assertEquals(DarkColors.surface.toArgb(), params[COLOR_SCHEME_DARK].getInt(EXTRA_NAVIGATION_BAR_COLOR))
    }

    @Test fun withoutCustomTabBrowserAPlainViewIntentOpens() {
        openDiscover()
        val i = tapAndGetIntent("Auf YouTube suchen")
        assertEquals(Intent.ACTION_VIEW, i.action)
        assertEquals("https://m.youtube.com/results?search_query=Rezept+shorts", i.dataString)
        assertNull(i.`package`)
        assertFalse(i.hasExtra(EXTRA_SESSION))
        assertFalse(i.hasExtra(EXTRA_ACTION_BUTTON_BUNDLE))
    }

    @Test fun termIsEditableAndShapesTheLinks() {
        installCustomTabBrowser()
        openDiscover()
        rule.onNodeWithText("Instagram sucht nach #rezept und braucht eine Anmeldung.").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextReplacement("Schnelle Pasta")
        rule.onNodeWithText("Instagram sucht nach #schnellepasta und braucht eine Anmeldung.").assertIsDisplayed()
        assertEquals("https://www.instagram.com/explore/tags/schnellepasta/", tapAndGetIntent("Auf Instagram suchen").dataString)
        assertEquals("https://www.tiktok.com/search?q=Schnelle+Pasta", tapAndGetIntent("Auf TikTok suchen").dataString)
    }

    @Test fun blankTermDisablesAllThreeButtons() {
        openDiscover()
        rule.onNodeWithContentDescription("Suchbegriff löschen").performClick()
        for (l in listOf("Auf YouTube suchen", "Auf TikTok suchen", "Auf Instagram suchen")) rule.onNodeWithText(l).assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("  ")
        rule.onNodeWithText("Auf TikTok suchen").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("Brot")
        rule.onNodeWithText("Auf TikTok suchen").assertIsEnabled()
    }

    @Test fun termSurvivesLeavingTheScreenAndBackReturnsToTheLibrary() {
        openDiscover()
        rule.onNode(hasSetTextAction()).performTextReplacement("Brot")
        rule.onNodeWithContentDescription("Zurück").performClick()
        rule.waitForText("Noch keine Rezepte")
        rule.onNodeWithText("Entdecken").performClick()
        rule.waitForText("So geht’s")
        rule.onNodeWithText("Brot").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("Rezept").fetchSemanticsNodes().isEmpty())
    }

    @Test fun emptyLibraryMentionsDiscover() {
        launch()
        rule.waitForText("Noch keine Rezepte")
        rule.onNodeWithText(
            "Entdecke Kochvideos im Browser und speichere sie mit einem Tipp. Oder teile ein Video aus TikTok, Instagram oder YouTube mit Snackable " +
                "oder füge den Link hier ein. Übernommen wird nur, was in der Beschreibung steht.",
        ).assertIsDisplayed()
    }
}
