package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartBackgroundTest {
    @Test
    fun `a page with white margins keeps the light background`() {
        assertNull(smartBackground(width = 100, height = 100) { _, _ -> WHITE })
    }

    @Test
    fun `margins of one colour give that colour`() {
        assertEquals(BLACK, smartBackground(width = 100, height = 100) { _, _ -> BLACK })
        assertEquals(RED, smartBackground(width = 100, height = 100) { _, _ -> RED })
    }

    @Test
    fun `a dark top with a light bottom takes the dark`() {
        assertEquals(BLACK, smartBackground(width = 100, height = 100) { _, y -> if (y < 50) BLACK else WHITE })
    }

    @Test
    fun `a tiny image keeps the light background`() {
        assertNull(smartBackground(width = 10, height = 10) { _, _ -> BLACK })
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val RED = 0xFFC02020.toInt()
    }
}
