package eu.kanade.tachiyomi.feature.reader.manga.components

import eu.kanade.tachiyomi.feature.reader.manga.state.PageZoomState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PanAcrossTest {
    @Test
    fun `an unzoomed page is never panned`() {
        assertFalse(PageZoomState().panAcross(side = 0.9f, width = 100f, height = 200f))
    }

    @Test
    fun `a tap at the right side pans left until the edge and then turns the page`() {
        val zoom = PageZoomState()

        zoom.zoomBy(factor = 2f, width = 100f, height = 200f)

        assertTrue(zoom.panAcross(side = 0.9f, width = 100f, height = 200f))
        assertEquals(-50f, zoom.offsetX)
        assertFalse(zoom.panAcross(side = 0.9f, width = 100f, height = 200f))
    }

    @Test
    fun `a tap in the middle is left to the reader`() {
        val zoom = PageZoomState()

        zoom.zoomBy(factor = 2f, width = 100f, height = 200f)

        assertFalse(zoom.panAcross(side = 0.5f, width = 100f, height = 200f))
    }
}
