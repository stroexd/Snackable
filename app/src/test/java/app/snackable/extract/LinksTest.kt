package app.snackable.extract

import app.snackable.data.Platform.INSTAGRAM
import app.snackable.data.Platform.TIKTOK
import app.snackable.data.Platform.YOUTUBE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    @Test fun platforms() = mapOf(
        "https://www.youtube.com/shorts/abc123XYZ_-" to YOUTUBE,
        "https://www.youtube.com/shorts/abc123XYZ_-?feature=share" to YOUTUBE,
        "https://youtu.be/abc123XYZ_-?si=x" to YOUTUBE,
        "https://m.youtube.com/watch?v=abc123XYZ_-" to YOUTUBE,
        "https://www.tiktok.com/@koch/video/7312345678901234567" to TIKTOK,
        "https://vm.tiktok.com/ZMabc/" to TIKTOK,
        "https://vt.tiktok.com/ZSabc/" to TIKTOK,
        "https://www.instagram.com/reel/C1abc/" to INSTAGRAM,
        "https://www.instagram.com/reels/C1abc/" to INSTAGRAM,
        "https://www.instagram.com/p/C1abc/?igsh=x" to INSTAGRAM,
        "https://www.instagram.com/koch_profil/" to null,
        "https://www.tiktok.com/@koch" to null,
        "https://example.com/rezept" to null,
        "https://www.youtube.com/" to null,
        "https://www.youtube.com/watch" to null,
        "" to null,
    ).forEach { (url, want) -> assertEquals(url, want, detectPlatform(url)) }

    @Test fun ids() {
        assertEquals("abc123XYZ_-", youtubeId("https://www.youtube.com/shorts/abc123XYZ_-?feature=share"))
        assertEquals("abc123XYZ_-", youtubeId("https://youtu.be/abc123XYZ_-?si=x"))
        assertEquals("abc123XYZ_-", youtubeId("https://m.youtube.com/watch?feature=x&v=abc123XYZ_-"))
        assertNull(youtubeId("https://www.youtube.com/@koch"))
    }

    @Test fun firstUrlInSharedText() {
        assertEquals("https://vm.tiktok.com/ZMabc/", firstUrl("Schau mal 😍 https://vm.tiktok.com/ZMabc/ lecker!"))
        assertEquals("https://youtu.be/abc123XYZ_-", firstUrl("Lecker: https://youtu.be/abc123XYZ_-. Und https://x.y"))
        assertNull(firstUrl("Kein Link hier"))
    }

    @Test fun instagramOpensAsPost() {
        assertEquals("https://www.instagram.com/reel/DgDFu_OiLXn/", instagramOpenUrl("https://www.instagram.com/p/DgDFu_OiLXn/?knvt=abc"))
        assertEquals("https://www.instagram.com/reel/C1abc/", instagramOpenUrl("https://instagram.com/koch/reel/C1abc/?igsh=x"))
        assertEquals("https://vm.tiktok.com/ZMabc/", instagramOpenUrl("https://vm.tiktok.com/ZMabc/"))
    }
}
