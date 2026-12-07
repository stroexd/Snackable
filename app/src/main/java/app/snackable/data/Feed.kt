package app.snackable.data

import org.json.JSONArray

/** One curated creator from `assets/creators.json`. [id] is the TikTok handle (without "@") or the YouTube channel id. */
data class Creator(val platform: Platform, val name: String, val id: String, val playlist: String? = null) {
    val key get() = "${platform.name}:$id"
}

/**
 * One video of the Snack-Feed. [creatorHandle] is "@handle" for TikTok and the channel id for YouTube.
 * [url] is the link form `RecipeStore.quickSave` understands; [key] is the canonical video key of the recipe store.
 */
data class FeedItem(val platform: Platform, val videoId: String, val url: String, val creatorName: String, val creatorHandle: String) {
    val key get() = "${platform.name.lowercase()}:$videoId"
    val creatorKey get() = "${platform.name}:$creatorHandle"
}

fun youtubeFeedItem(c: Creator, id: String) = FeedItem(Platform.YOUTUBE, id, "https://www.youtube.com/shorts/$id", c.name, c.id)

fun tiktokFeedItem(c: Creator, id: String) = FeedItem(Platform.TIKTOK, id, "https://www.tiktok.com/@${c.id}/video/$id", c.name, "@${c.id}")

/** `creators.json`: an array of `{platform, name, channelId+playlist | handle}`; entries that do not fit are ignored. */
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
            else -> null
        }
    }
}

/**
 * The creators of one platform in this day's order: deterministic for a given [epochDay] (the seed), different every day.
 * (`java.util.Random` is specified by its algorithm, so the same day gives the same order on every device.)
 */
fun dayOrder(creators: List<Creator>, epochDay: Long): List<Creator> = creators.shuffled(java.util.Random(epochDay))

/** YouTube and TikTok creators alternating (Y, T, Y, T …); the longer list's rest follows. */
fun <T> interleave(a: List<T>, b: List<T>): List<T> = buildList {
    for (i in 0 until maxOf(a.size, b.size)) { a.getOrNull(i)?.let(::add); b.getOrNull(i)?.let(::add) }
}

/**
 * Round robin over [groups] (one list per creator, newest first, groups in creator order): one video of each creator in
 * turn, never the same creator twice in a row, and never the creator of [previous] first. When only that one creator is
 * left, its rest is dropped (it would break the rule; it comes again with the next batch or day).
 */
fun roundRobin(groups: List<List<FeedItem>>, previous: String? = null): List<FeedItem> {
    val queues = groups.filter { it.isNotEmpty() }.map { ArrayDeque(it) }
    val out = ArrayList<FeedItem>()
    var last = previous
    do {
        var progressed = false
        for (q in queues) {
            if (q.isNotEmpty() && q.first().creatorKey != last) {
                val item = q.removeFirst()
                out += item
                last = item.creatorKey
                progressed = true
            }
        }
    } while (progressed)
    return out
}

/**
 * Entscheidung §2: [groups] (per creator, newest first) without videos already saved ([saved] = canonical video keys) and
 * without duplicates of [skip] (keys already in the feed); unseen videos first, seen ones ([seen] = video ids) at the end.
 */
fun mixFeed(groups: List<List<FeedItem>>, saved: Set<String>, seen: Set<String>, skip: Set<String> = emptySet(), previous: String? = null): List<FeedItem> {
    val open = groups.map { g -> g.filter { it.key !in saved && it.key !in skip } }
    val fresh = roundRobin(open.map { g -> g.filter { it.videoId !in seen } }, previous)
    val old = roundRobin(open.map { g -> g.filter { it.videoId in seen } }, fresh.lastOrNull()?.creatorKey ?: previous)
    return fresh + old
}
