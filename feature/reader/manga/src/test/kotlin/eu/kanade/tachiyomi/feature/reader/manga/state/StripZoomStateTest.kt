package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StripZoomStateTest {
    private fun zoom(isZoomOutEnabled: Boolean = false): StripZoomState =
        StripZoomState().apply {
            this.isZoomOutEnabled = isZoomOutEnabled
            setViewport(width = 400, height = 800)
        }

    @Test
    fun `a pinch zooms between 1 and 3 times`() {
        val zoom = zoom()

        zoom.zoomBy(0.5f)
        assertEquals(1f, zoom.scale)
        assertFalse(zoom.isZoomedIn)

        zoom.zoomBy(2f)
        assertEquals(2f, zoom.scale)
        assertTrue(zoom.isZoomedIn)

        zoom.zoomBy(4f)
        assertEquals(3f, zoom.scale)
    }

    @Test
    fun `zoom out lets the strip shrink to half and lays it out taller`() {
        val zoom = zoom(isZoomOutEnabled = true)

        zoom.zoomBy(0.8f)
        assertEquals(0.8f, zoom.layoutScale)

        zoom.zoomBy(0.1f)
        assertEquals(0.5f, zoom.scale)
        assertEquals(0.5f, zoom.layoutScale)

        // Zoomed out, the strip stays centered.
        zoom.panBy(dx = 100f, dy = 100f)
        assertEquals(0f, zoom.offsetX)
        assertEquals(0f, zoom.offsetY)

        zoom.zoomBy(4f)
        assertEquals(1f, zoom.layoutScale)
    }

    @Test
    fun `a zoomed strip pans only as far as its hidden edges`() {
        val zoom = zoom()

        zoom.zoomBy(2f)

        // Twice as big, half of each side is hidden: 200 px across and 400 px down.
        assertEquals(400f, zoom.panBy(dx = 1000f, dy = 1000f))
        assertEquals(200f, zoom.offsetX)
        assertEquals(400f, zoom.offsetY)
        assertEquals(-800f, zoom.panBy(dx = -1000f, dy = -1000f))
        assertEquals(-200f, zoom.offsetX)

        // Pinching back in brings the pan inside the smaller strip.
        zoom.zoomBy(0.75f)
        assertEquals(-100f, zoom.offsetX)
        assertEquals(-200f, zoom.offsetY)
    }

    @Test
    fun `scrolling back toward the centered strip stops at the center`() {
        val zoom = zoom()

        zoom.zoomBy(2f)
        zoom.panBy(dx = 0f, dy = 150f)

        assertEquals(-150f, zoom.panTowardCenter(-500f))
        assertEquals(0f, zoom.offsetY)
        assertEquals(0f, zoom.panTowardCenter(-500f))
    }

    @Test
    fun `double tap zooms twice toward the tapped point and back out`() {
        val zoom = zoom()
        val target = zoom.doubleTapTarget(x = 100f, y = 700f)

        assertEquals(StripZoomTarget(scale = 2f, offsetX = 100f, offsetY = -300f), target)

        zoom.zoomBy(2.5f)
        assertEquals(StripZoomTarget(scale = 1f, offsetX = 0f, offsetY = 0f), zoom.doubleTapTarget(x = 0f, y = 0f))
    }

    @Test
    fun `double tap from a zoomed out strip goes back to the default zoom`() {
        val zoom = zoom(isZoomOutEnabled = true)

        zoom.zoomBy(0.6f)

        assertEquals(1f, zoom.doubleTapTarget(x = 200f, y = 400f).scale)
    }

    @Test
    fun `a tap at the corner keeps the double tap zoom inside the strip`() {
        val target = zoom().doubleTapTarget(x = -400f, y = 2000f)

        assertEquals(200f, target.offsetX)
        assertEquals(-400f, target.offsetY)
    }

    @Test
    fun `a sideways fling ends inside the zoomed strip`() {
        val zoom = zoom()

        zoom.zoomBy(2f)

        assertEquals(40f, zoom.flingTargetX(200f))
        assertEquals(-200f, zoom.flingTargetX(-10_000f))
    }
}
