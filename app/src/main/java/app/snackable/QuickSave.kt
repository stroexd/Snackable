package app.snackable

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import app.snackable.extract.firstUrl

// "Sofort speichern" from the share sheet: only calls RecipeStore.quickSave and says the result as a toast; no screen of Snackable.
// (The Snack-Feed saves through the same RecipeStore.quickSave, but shows the result on its button instead, DESIGN.md 4.7.)

private fun Context.quickSave(url: String?) {
    val result = (applicationContext as SnackableApp).store.quickSave(url.orEmpty())
    Toast.makeText(applicationContext, result.text, Toast.LENGTH_SHORT).show()
}

/**
 * Share sheet (ACTION_SEND, text/plain) of other apps: saves the first link of the text, toasts, and is gone before it
 * was ever shown (Theme.NoDisplay, no own task, not in recents), so the user stays in TikTok/Instagram/YouTube.
 */
class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            quickSave(intent?.getStringExtra(Intent.EXTRA_TEXT)?.let(::firstUrl))
        } finally {
            finish() // NoDisplay requires finishing in onCreate
        }
    }
}
