package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ContentBoundsTest {
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()

    @Test
    fun `white borders around the art are cropped`() {
        val bounds =
            findContentBounds(width = 100, height = 200) { x, y -> if (x in 10..89 && y in 20..179) black else white }

        assertEquals(ContentBounds(left = 10, top = 20, right = 90, bottom = 180), bounds)
    }

    @Test
    fun `near white noise in the border still counts as border`() {
        val bounds =
            findContentBounds(width = 100, height = 100) { x, y ->
                if (x in 5..94 && y in 5..94) black else 0xFFF0F2F4.toInt()
            }

        assertEquals(ContentBounds(left = 5, top = 5, right = 95, bottom = 95), bounds)
    }

    @Test
    fun `a page without borders, a blank page and a mostly blank page stay whole`() {
        assertNull(findContentBounds(width = 50, height = 50) { x, y -> if ((x + y) % 2 == 0) white else black })
        assertNull(findContentBounds(width = 50, height = 50) { _, _ -> white })
        assertNull(
            findContentBounds(width = 100, height = 100) { x, y -> if (x in 40..49 && y in 40..49) black else white },
        )
    }
}
