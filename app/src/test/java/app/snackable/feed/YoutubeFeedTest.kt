package app.snackable.feed

import app.snackable.data.Platform
import app.snackable.data.parseCreators
import app.snackable.fixture
import app.snackable.parseYoutubeFeedIds
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sprint 8b C1: the Atom feed of a Shorts playlist; the fixture is the real feed of Chefkoch (07.12.2026), cut to 4 entries. */
class YoutubeFeedTest {
    @Test fun `only the video ids are read, newest first`() {
        assertEquals(listOf("9z5-MbB075w", "AEMFw-GDfWM", "KE5dR6ZWtDw", "tWiq3TryT6A"), parseYoutubeFeedIds(fixture("youtube_feed_chefkoch.xml")))
    }

    @Test fun `channel id and playlist id of the feed head are no videos`() {
        val ids = parseYoutubeFeedIds(fixture("youtube_feed_chefkoch.xml"))
        assertEquals(false, "UC0OcMVmcGhW0pf5diXEgheA" in ids)
    }

    @Test fun `ids of the wrong length, duplicates and an empty or broken page give what is valid`() {
        assertEquals(listOf("abcdefghijk"), parseYoutubeFeedIds("<yt:videoId>abcdefghijk</yt:videoId><yt:videoId>abcdefghijk</yt:videoId><yt:videoId>kurz</yt:videoId><yt:videoId>zu_lang_12345</yt:videoId>"))
        assertEquals(emptyList<String>(), parseYoutubeFeedIds(""))
        assertEquals(emptyList<String>(), parseYoutubeFeedIds("<html>Error 404</html>"))
    }

    @Test fun `escaped text of titles and descriptions never gives an id`() {
        assertEquals(listOf("abcdefghijk"), parseYoutubeFeedIds("<yt:videoId>abcdefghijk</yt:videoId><title>&lt;yt:videoId&gt;zzzzzzzzzzz&lt;/yt:videoId&gt;</title>"))
    }

    @Test fun `all 17 playlists of the curated list are UUSH playlists the feed address takes`() {
        val yt = parseCreators(java.io.File("src/main/assets/creators.json").readText()).filter { it.platform == Platform.YOUTUBE }
        assertEquals(17, yt.size)
        assertEquals(true, yt.all { Regex("UUSH[A-Za-z0-9_-]{22}").matches(it.playlist!!) })
    }
}
