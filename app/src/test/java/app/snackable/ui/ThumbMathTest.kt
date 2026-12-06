package app.snackable.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbMathTest {
    @Test fun sampleKeepsShortSideAtLeastTarget() {
        assertEquals(1, sampleSize(720))
        assertEquals(1, sampleSize(1439))
        assertEquals(2, sampleSize(1440))
        assertEquals(4, sampleSize(3072))  // phone photo 4080 × 3072: decode at 1020 × 768, then crop and scale to 720
        assertEquals(1, sampleSize(200))
    }

    @Test fun squareIsShortSideCappedNeverUp() {
        assertEquals(720, squareSide(1080, 1920)) // 9:16 video frame
        assertEquals(720, squareSide(4080, 3072)) // landscape photo: short side counts, not width
        assertEquals(320, squareSide(320, 400))
        assertEquals(2, squareSide(4000, 2))
    }

    @Test fun youtubePrefersOriginalAspectThenGivenUrl() {
        val given = "https://i.ytimg.com/vi/BRcogc-Erls/maxresdefault.jpg?sqp=x&rs=y"
        assertEquals(listOf("https://i.ytimg.com/vi/BRcogc-Erls/oardefault.jpg", given), thumbCandidates(given))
        assertEquals(listOf("https://i.ytimg.com/vi/BRcogc-Erls/oardefault.jpg", "https://i.ytimg.com/vi_webp/BRcogc-Erls/hq720.webp"),
            thumbCandidates("https://i.ytimg.com/vi_webp/BRcogc-Erls/hq720.webp"))
        val tiktok = "https://p16-sign.tiktokcdn.com/thumb.jpeg"
        assertEquals(listOf(tiktok), thumbCandidates(tiktok))
    }
}
