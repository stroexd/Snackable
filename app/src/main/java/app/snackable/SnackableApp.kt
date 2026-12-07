package app.snackable

import android.app.Application

/** Lives as long as the process, with or without an activity: owner of the recipe store (quick saves run without UI). */
class SnackableApp : Application() {
    val store by lazy { RecipeStore(this) }
}
