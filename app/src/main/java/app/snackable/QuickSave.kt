package app.snackable

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import app.snackable.extract.firstUrl

// Sprint 7: the two entries of "Sofort speichern". Both only call RecipeStore.quickSave and say the result as a toast;
// neither shows a screen of Snackable.

private fun Context.quickSave(url: String?, shared: Boolean = false) {
    val result = (applicationContext as SnackableApp).store.quickSave(url.orEmpty())
    val text = if (shared && result == QuickSaveResult.NOT_A_VIDEO) QuickSaveTexts.SHARED_NOT_A_VIDEO else result.text
    Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
}

/**
 * Custom Tab action button ("Rezept speichern"). Chrome sends the PendingIntent with the page's current URL as the intent's
 * data, so the link is whatever the user scrolled to. A receiver instead of an activity on purpose: it has no window and no
 * task, so the Custom Tab never loses the screen (no flash, no task switch, no background-activity-start rules), the
 * toast still shows, and the tab stays open. Not exported; only the PendingIntent below (Snackable's own identity) reaches it.
 */
class SaveReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = context.quickSave(intent.dataString)
}

/**
 * For the Custom Tab's action button (KEY_PENDING_INTENT) and its menu item "Rezept speichern". Explicit broadcast to
 * [SaveReceiver]; FLAG_MUTABLE so that Chrome can put the current URL in as the intent's data.
 */
fun saveRecipePendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context, 0, Intent(context, SaveReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
)

/**
 * Share sheet (ACTION_SEND, text/plain) of other apps: saves the first link of the text, toasts, and is gone before it
 * was ever shown (Theme.NoDisplay, no own task, not in recents), so the user stays in TikTok/Instagram/YouTube.
 */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            quickSave(intent?.getStringExtra(Intent.EXTRA_TEXT)?.let(::firstUrl), shared = true)
        } finally {
            finish() // NoDisplay requires finishing in onCreate
        }
    }
}
