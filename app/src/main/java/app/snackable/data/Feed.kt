package app.snackable.data

import org.json.JSONArray

/**
 * One curated creator from `assets/creators.json`. [id] is the TikTok or Instagram handle (without "@") or the YouTube
 * channel id; [reels] are the curated Instagram reel shortcodes (Entscheidung §6.3, empty for the other platforms).
 */
data class Creator(val platform: Platform, val name: String, val id: String, val playlist: String? = null, val reels: List<String> = emptyList()) {
    val key get() = "${platform.name}:$id"
}

/**
 * One video of the Snack-Feed. [creatorHandle] is "@handle" for TikTok and Instagram and the channel id for YouTube.
 * [url] is the link form `RecipeStore.quickSave` understands; [key] is the canonical video key of the recipe store.
 * [posterUrl] is the preview image for the loading state only (Entscheidung §6.4 Nr. 2): YouTube `oardefault`, TikTok `coverUrl`,
 * none for Instagram; it is never saved as a recipe image.
 */
data class FeedItem(
    val platform: Platform, val videoId: String, val url: String, val creatorName: String, val creatorHandle: String,
    val posterUrl: String? = null,
) {
    val key get() = "${platform.name.lowercase()}:$videoId"
    val creatorKey get() = "${platform.name}:$creatorHandle"
}

fun youtubeFeedItem(c: Creator, id: String) =
    FeedItem(Platform.YOUTUBE, id, "https://www.youtube.com/shorts/$id", c.name, c.id, "https://i.ytimg.com/vi/$id/oardefault.jpg")

fun tiktokFeedItem(c: Creator, id: String, posterUrl: String? = null) =
    FeedItem(Platform.TIKTOK, id, "https://www.tiktok.com/@${c.id}/video/$id", c.name, "@${c.id}", posterUrl)

/** Instagram: the reel's own embed is the poster, so there is none. The link is the canonical reel link of the recipe store. */
fun instagramFeedItem(c: Creator, code: String) = FeedItem(Platform.INSTAGRAM, code, "https://www.instagram.com/reel/$code/", c.name, "@${c.id}")

private val REEL_CODE = Regex("""[A-Za-z0-9_-]{5,30}""")

/**
 * `creators.json`: an array of `{platform, name, channelId+playlist | handle | handle+reels}`; entries that do not fit are ignored.
 * Instagram: `{"platform":"instagram","name":"…","handle":"chefkoch","reels":["Dgpzt0RRZ1K", …]}`; codes that are no shortcode
 * and duplicates are dropped, an Instagram creator without any reel is ignored.
 */
fun parseCreators(json: String): List<Creator> {
    val a = JSONArray(json)
    return (0 until a.length()).mapNotNull { i ->
        val o = a.optJSONObject(i) ?: return@mapNotNull null
        val name = o.optString("name").ifBlank { return@mapNotNull null }
        when (o.optString("platform")) {
            "youtube" -> {
                val channel = o.optString("channelId").ifBlank { return@mapNotNull null }
                Creator(Platform.YOUTUBE, name, channel, o.optString("playlist").ifBlank { return@mapNotNull null })
            }
            "tiktok" -> Creator(Platform.TIKTOK, name, o.optString("handle").trimStart('@').ifBlank { return@mapNotNull null })
            "instagram" -> {
                val reels = o.optJSONArray("reels")?.let { r -> (0 until r.length()).map { r.optString(it).trim() } }.orEmpty()
                    .filter { REEL_CODE.matches(it) }.distinct()
                if (reels.isEmpty()) return@mapNotNull null
                Creator(Platform.INSTAGRAM, name, o.optString("handle").trimStart('@').ifBlank { return@mapNotNull null }, reels = reels)
            }
            else -> null
        }
    }
}

/**
 * The creators of one platform in this day's order: deterministic for a given [epochDay] (the seed), different every day.
 * (`java.util.Random` is specified by its algorithm, so the same day gives the same order on every device.)
 */
fun dayOrder(creators: List<Creator>, epochDay: Long): List<Creator> = creators.shuffled(java.util.Random(epochDay))

/** Entscheidung §6.4 Nr. 1: no creator twice among this many consecutive pages (once that many creators delivered). */
const val CREATOR_WINDOW = 5
private val PLATFORM_CYCLE = listOf(Platform.YOUTUBE, Platform.TIKTOK, Platform.INSTAGRAM)

/**
 * Orders [groups] (one list per creator, newest first, groups in creator order) behind [recent] (the pages before, which
 * are not changed): the platforms take turns (YouTube, TikTok, Instagram, as far as they have videos), within a platform
 * the creator with the most videos left goes first (ties: the one longest not shown, then group order), and no creator
 * comes twice within [CREATOR_WINDOW] pages. With fewer creators the window shrinks to their number (at least 2, so one
 * creator never follows itself). Videos that would break the rule at the end (only few creators are left) are dropped:
 * they come again with the next day or batch.
 */
fun spread(groups: List<List<FeedItem>>, recent: List<FeedItem> = emptyList()): List<FeedItem> {
    val queues = groups.filter { it.isNotEmpty() }.map { ArrayDeque(it) }
    val creators = (queues.map { it.first().creatorKey } + recent.map { it.creatorKey }).toSet().size
    val window = maxOf(2, minOf(CREATOR_WINDOW, creators)) - 1
    val last = ArrayDeque(recent.takeLast(window).map { it.creatorKey })
    val usedAt = HashMap<String, Int>() // creator key -> step of its latest page (-1 = before)
    var step = 0
    recent.forEach { usedAt[it.creatorKey] = step++ }
    var platform = recent.lastOrNull()?.platform
    val out = ArrayList<FeedItem>()
    while (true) {
        val from = platform?.let { PLATFORM_CYCLE.indexOf(it) + 1 } ?: 0
        val pick = PLATFORM_CYCLE.indices.firstNotNullOfOrNull { i ->
            val p = PLATFORM_CYCLE[(from + i) % PLATFORM_CYCLE.size]
            queues.filter { it.isNotEmpty() && it.first().platform == p && it.first().creatorKey !in last }
                .minWithOrNull(compareByDescending<ArrayDeque<FeedItem>> { it.size }.thenBy { usedAt[it.first().creatorKey] ?: -1 })
        } ?: break
        val item = pick.removeFirst()
        out += item
        platform = item.platform
        usedAt[item.creatorKey] = step++
        last.addLast(item.creatorKey)
        while (last.size > window) last.removeFirst()
    }
    return out
}

/**
 * Entscheidung §2: [groups] (per creator, newest first) without videos already saved ([saved] = canonical video keys) and
 * without duplicates of [skip] (keys already in the feed); unseen videos first, seen ones ([seen] = video ids) at the end,
 * both ordered by [spread] behind [recent] (the last pages already in the feed).
 */
fun mixFeed(groups: List<List<FeedItem>>, saved: Set<String>, seen: Set<String>, skip: Set<String> = emptySet(), recent: List<FeedItem> = emptyList()): List<FeedItem> {
    val open = groups.map { g -> g.filter { it.key !in saved && it.key !in skip } }
    val fresh = spread(open.map { g -> g.filter { it.videoId !in seen } }, recent)
    val old = spread(open.map { g -> g.filter { it.videoId in seen } }, recent + fresh)
    return fresh + old
}
