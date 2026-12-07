package app.snackable

import android.app.Application
import app.snackable.data.parseCreators
import app.snackable.ui.FeedPort
import app.snackable.ui.PlayerSurface
import app.snackable.ui.RepositoryFeedPort
import app.snackable.ui.WebPlayerSurface
import java.io.File

/** Lives as long as the process, with or without an activity: owner of the recipe store (quick saves run without UI) and of the Snack-Feed's data. */
class SnackableApp : Application() {
    val store by lazy { RecipeStore(this) }

    /** Sprint 8: video lists of the curated creators. Loads nothing until the feed screen reads `feed.items`. */
    val feed by lazy {
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "0"
        val sources = FeedSources(
            WebViewYoutubePlaylistSource(this), HttpTiktokEmbedSource(version), File(filesDir, "feed_cache.json"),
            isOnline = { isOnline(this) }, log = { android.util.Log.i("SnackableFeed", it) },
        )
        FeedRepository(
            creators = assets.open("creators.json").bufferedReader().use { parseCreators(it.readText()) },
            sources = sources,
            seenFile = File(filesDir, "feed_seen.json"),
            savedKeys = { store.ensureLoaded().mapNotNull { it.canonicalKey() }.toSet() },
            save = store::quickSave,
            isOnline = { isOnline(this) },
        )
    }

    /** What the Snack-Feed screen talks to: the [feed] above; tests put a fake here. */
    var feedPort: FeedPort = RepositoryFeedPort { feed }
    /** The embed players of the Snack-Feed pages: WebViews; tests put a fake here. */
    var playerSurface: PlayerSurface = WebPlayerSurface
}
