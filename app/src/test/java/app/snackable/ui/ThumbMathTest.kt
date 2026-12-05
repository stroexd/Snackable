package app.snackable.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbMathTest {
    @Test fun sampleKeepsAtLeastTargetWidth() {
        assertEquals(1, sampleSize(480))
        assertEquals(1, sampleSize(959))
        assertEquals(2, sampleSize(960))
        assertEquals(8, sampleSize(4032))  // phone photo: decode at 504 px, then scale to 480
        assertEquals(1, sampleSize(200))
    }

    @Test fun scaledToWidthNeverUp() {
        assertEquals(480 to 600, scaledSize(1080, 1350))
        assertEquals(320 to 400, scaledSize(320, 400))
        assertEquals(480 to 1, scaledSize(4000, 2))
    }
}
