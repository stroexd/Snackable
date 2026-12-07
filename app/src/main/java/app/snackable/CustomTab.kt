package app.snackable

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.util.SparseArray
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.snackable.ui.theme.DarkColors
import app.snackable.ui.theme.LightColors

/*
 * Custom Tab without androidx.browser: a plain ACTION_VIEW intent carrying the Custom Tabs protocol's extras.
 * Source of every key and value below: androidx.browser.customtabs.CustomTabsIntent (+ CustomTabColorSchemeParams),
 * https://github.com/androidx/androidx/blob/androidx-main/browser/browser/src/main/java/androidx/browser/customtabs/CustomTabsIntent.java
 * (read 07.12.2026). A browser that does not know an extra ignores it.
 */

/** CustomTabsIntent.EXTRA_SESSION: must be present, even with a null binder, or the browser does not treat the intent as a Custom Tab. */
const val EXTRA_SESSION = "android.support.customtabs.extra.SESSION"
/** CustomTabsIntent.EXTRA_COLOR_SCHEME (Int) and its values COLOR_SCHEME_SYSTEM/LIGHT/DARK. */
const val EXTRA_COLOR_SCHEME = "androidx.browser.customtabs.extra.COLOR_SCHEME"
const val COLOR_SCHEME_SYSTEM = 0
const val COLOR_SCHEME_LIGHT = 1
const val COLOR_SCHEME_DARK = 2
/** CustomTabsIntent.EXTRA_COLOR_SCHEME_PARAMS: SparseParcelableArray of Bundles keyed by COLOR_SCHEME_LIGHT/DARK. */
const val EXTRA_COLOR_SCHEME_PARAMS = "androidx.browser.customtabs.extra.COLOR_SCHEME_PARAMS"
/** CustomTabsIntent.EXTRA_TOOLBAR_COLOR / EXTRA_NAVIGATION_BAR_COLOR (Int ARGB; here inside the scheme-params bundles). */
const val EXTRA_TOOLBAR_COLOR = "android.support.customtabs.extra.TOOLBAR_COLOR"
const val EXTRA_NAVIGATION_BAR_COLOR = "androidx.browser.customtabs.extra.NAVIGATION_BAR_COLOR"
/** CustomTabsIntent.EXTRA_TITLE_VISIBILITY_STATE (Int): NO_TITLE = 0, SHOW_PAGE_TITLE = 1. */
const val EXTRA_TITLE_VISIBILITY_STATE = "android.support.customtabs.extra.TITLE_VISIBILITY"
const val SHOW_PAGE_TITLE = 1
/** CustomTabsIntent.EXTRA_ENABLE_URLBAR_HIDING (Boolean). */
const val EXTRA_ENABLE_URLBAR_HIDING = "android.support.customtabs.extra.ENABLE_URLBAR_HIDING"
/** CustomTabsIntent.EXTRA_ACTION_BUTTON_BUNDLE (Bundle) with KEY_ID (TOOLBAR_ACTION_BUTTON_ID = 0), KEY_ICON (Bitmap), KEY_DESCRIPTION, KEY_PENDING_INTENT. */
const val EXTRA_ACTION_BUTTON_BUNDLE = "android.support.customtabs.extra.ACTION_BUTTON_BUNDLE"
const val KEY_ID = "android.support.customtabs.customaction.ID"
const val TOOLBAR_ACTION_BUTTON_ID = 0
const val KEY_ICON = "android.support.customtabs.customaction.ICON"
const val KEY_DESCRIPTION = "android.support.customtabs.customaction.DESCRIPTION"
const val KEY_PENDING_INTENT = "android.support.customtabs.customaction.PENDING_INTENT"
/** CustomTabsIntent.EXTRA_TINT_ACTION_BUTTON (Boolean): the browser tints the (monochrome) icon to fit the toolbar. */
const val EXTRA_TINT_ACTION_BUTTON = "android.support.customtabs.extra.TINT_ACTION_BUTTON"
/** CustomTabsIntent.EXTRA_MENU_ITEMS (ArrayList<Bundle>) with KEY_MENU_ITEM_TITLE + KEY_PENDING_INTENT per item. */
const val EXTRA_MENU_ITEMS = "android.support.customtabs.extra.MENU_ITEMS"
const val KEY_MENU_ITEM_TITLE = "android.support.customtabs.customaction.MENU_ITEM_TITLE"
/** CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION: a browser with a service for this action supports Custom Tabs (CustomTabsClient.getPackageName). */
const val ACTION_CUSTOM_TABS_CONNECTION = "android.support.customtabs.action.CustomTabsService"

const val SAVE_LABEL = "Rezept speichern"

/** Same probe as CustomTabsClient.getPackageName: which apps open a plain web link? */
internal fun browserProbe() = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.example.com"))
internal fun tabServiceProbe(pkg: String) = Intent(ACTION_CUSTOM_TABS_CONNECTION).setPackage(pkg)

/** A browser that supports Custom Tabs (the default one if it does, else the first), or null. */
fun customTabBrowser(context: Context): String? {
    val pm = context.packageManager
    val supporting = pm.queryIntentActivities(browserProbe(), 0)
        .mapNotNull { it.activityInfo?.packageName }
        .distinct()
        .filter { pm.queryIntentServices(tabServiceProbe(it), 0).isNotEmpty() }
    val default = pm.resolveActivity(browserProbe(), 0)?.activityInfo?.packageName
    return supporting.firstOrNull { it == default } ?: supporting.firstOrNull()
}

private fun saveIcon(context: Context): Bitmap {
    val px = (24 * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    context.getDrawable(R.drawable.ic_save_recipe)!!.apply { setBounds(0, 0, px, px) }.draw(Canvas(bmp))
    return bmp
}

private fun Color.argb() = toArgb()

/**
 * The intent for [url]. With a Custom-Tab browser: its package is set (so no app link opens the TikTok/Instagram app),
 * toolbar = `surface` per colour scheme, page title, no URL-bar hiding (the button would vanish while scrolling),
 * action button "Rezept speichern" (bookmark_add) and the same action as a menu item (labelled fallback, Auflage A3).
 * Without one: a plain VIEW intent for the default browser.
 */
fun customTabIntent(context: Context, url: String, save: PendingIntent): Intent {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val browser = customTabBrowser(context) ?: return intent
    intent.setPackage(browser)
    intent.putExtras(Bundle().apply { putBinder(EXTRA_SESSION, null) })
    intent.putExtra(EXTRA_COLOR_SCHEME, COLOR_SCHEME_SYSTEM)
    fun scheme(surface: Int) = Bundle().apply { putInt(EXTRA_TOOLBAR_COLOR, surface); putInt(EXTRA_NAVIGATION_BAR_COLOR, surface) }
    val params = SparseArray<Bundle>().apply {
        put(COLOR_SCHEME_LIGHT, scheme(LightColors.surface.argb()))
        put(COLOR_SCHEME_DARK, scheme(DarkColors.surface.argb()))
    }
    intent.putExtras(Bundle().apply { putSparseParcelableArray(EXTRA_COLOR_SCHEME_PARAMS, params) })
    intent.putExtra(EXTRA_TITLE_VISIBILITY_STATE, SHOW_PAGE_TITLE)
    intent.putExtra(EXTRA_ENABLE_URLBAR_HIDING, false)
    intent.putExtra(EXTRA_ACTION_BUTTON_BUNDLE, Bundle().apply {
        putInt(KEY_ID, TOOLBAR_ACTION_BUTTON_ID)
        putParcelable(KEY_ICON, saveIcon(context))
        putString(KEY_DESCRIPTION, SAVE_LABEL)
        putParcelable(KEY_PENDING_INTENT, save)
    })
    intent.putExtra(EXTRA_TINT_ACTION_BUTTON, true)
    intent.putParcelableArrayListExtra(EXTRA_MENU_ITEMS, arrayListOf(Bundle().apply {
        putString(KEY_MENU_ITEM_TITLE, SAVE_LABEL)
        putParcelable(KEY_PENDING_INTENT, save)
    }))
    return intent
}

/** Opens [url] in a Custom Tab; [save] is what the browser fires when the user taps "Rezept speichern" (it adds the current URL). */
fun openInCustomTab(context: Context, url: String, save: PendingIntent) {
    context.startActivity(customTabIntent(context, url, save))
}

/**
 * TODO(Sprint 7 Integration): placeholder, the ONLY one. CODE-A delivers `saveRecipePendingIntent(context)`
 * (explicit mutable broadcast, Auflage A2); replace this function's body/call with it.
 */
fun placeholderSavePendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context, 0,
    Intent("app.snackable.SAVE_RECIPE").setComponent(ComponentName(context, "app.snackable.SaveReceiver")),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
)
