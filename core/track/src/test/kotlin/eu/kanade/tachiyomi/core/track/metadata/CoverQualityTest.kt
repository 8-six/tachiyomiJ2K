package eu.kanade.tachiyomi.core.track.metadata

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoverQualityTest {
    @Test
    fun `the size and the shape tell what an image is good for`() {
        assertEquals(CoverQuality.GOOD, CoverQuality.ofSize(width = 690, height = 1000))
        assertEquals(CoverQuality.GOOD, CoverQuality.ofSize(width = 1200, height = 1800))
        assertEquals(CoverQuality.LOW, CoverQuality.ofSize(width = 480, height = 700))
        assertEquals(CoverQuality.TINY, CoverQuality.ofSize(width = 200, height = 300))
        assertEquals(CoverQuality.BANNER, CoverQuality.ofSize(width = 1900, height = 400))
    }

    @Test
    fun `a square icon or a strip is no good cover however big it is`() {
        assertEquals(CoverQuality.LOW, CoverQuality.ofSize(width = 1500, height = 1500))
        assertEquals(CoverQuality.LOW, CoverQuality.ofSize(width = 800, height = 4000))
    }

    @Test
    fun `without a size nothing is known`() {
        assertEquals(CoverQuality.UNKNOWN, CoverQuality.ofSize(width = null, height = 1000))
        assertEquals(CoverQuality.UNKNOWN, CoverQuality.ofSize(width = 0, height = 0))
    }
}
