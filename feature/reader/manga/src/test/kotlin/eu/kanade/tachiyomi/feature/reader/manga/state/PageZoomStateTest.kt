package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageZoomStateTest {
    private val viewer = Size(width = 100f, height = 200f)

    @Test
    fun `a pinch keeps the point under the fingers in place`() {
        val zoom = PageZoomState(PageFit(viewer = viewer, content = viewer))

        // A quarter into the page, 25 px from the center, which doubles to 50: the page moves back by the difference.
        zoom.zoomBy(factor = 2f, focus = Offset(x = 75f, y = 100f))

        assertEquals(2f, zoom.scale)
        assertEquals(Offset(x = -25f, y = 0f), zoom.offset)
    }

    @Test
    fun `pinch zoom stays between the opening scale and four times it`() {
        val start = PageZoom(scale = 2f, offset = Offset.Zero)
        val zoom = PageZoomState(PageFit(viewer = viewer, content = viewer, start = start))

        zoom.zoomBy(0.1f)
        assertEquals(2f, zoom.scale)

        zoom.zoomBy(10f)
        assertEquals(8f, zoom.scale)
    }

    @Test
    fun `a page with bands around it pans only to its own edges`() {
        // 100 by 100 in the middle of a viewer twice as tall: twice as large it only just fills the height.
        val zoom = PageZoomState(PageFit(viewer = viewer, content = Size(width = 100f, height = 100f)))

        zoom.zoomBy(2f)

        assertEquals(Offset(x = 50f, y = 0f), zoom.panBy(Offset(x = 500f, y = 500f)))
        assertFalse(zoom.canPan(Offset(x = 30f, y = 0f)))
        assertFalse(zoom.canPan(Offset(x = 0f, y = 30f)))
        assertTrue(zoom.canPan(Offset(x = -30f, y = 0f)))
    }

    @Test
    fun `a mostly vertical move does not pan a page that only hides its sides`() {
        val zoom = PageZoomState(PageFit(viewer = viewer, content = Size(width = 100f, height = 100f)))

        zoom.zoomBy(2f)

        assertFalse(zoom.canPan(Offset(x = 20f, y = 30f)))
    }

    @Test
    fun `an eased double tap ends where the instant one does and a second one zooms out`() =
        runTest {
            val fit = PageFit(viewer = viewer, content = viewer)
            val eased = PageZoomState(fit)
            val instant = PageZoomState(fit)

            withContext(SteadyClock()) {
                eased.animateDoubleTap(focus = Offset.Zero, spec = tween(200))
                instant.animateDoubleTap(focus = Offset.Zero, spec = snap())
            }

            assertEquals(PageZoom(scale = 2f, offset = Offset(x = 50f, y = 100f)), eased.shown())
            assertEquals(eased.shown(), instant.shown())

            withContext(SteadyClock()) { instant.animateDoubleTap(focus = Offset.Zero, spec = snap()) }

            assertEquals(fit.start, instant.shown())
        }

    @Test
    fun `the landscape zoom opens at the other side when turning back and leaves a pinched page alone`() =
        runTest {
            val landscape = PageZoom(scale = 2f, offset = Offset(x = 50f, y = 0f))
            val fit = PageFit(viewer = viewer, content = Size(width = 100f, height = 50f), landscape = landscape)
            val back = PageZoomState(fit)
            val pinched = PageZoomState(fit)

            pinched.zoomBy(3f)

            withContext(SteadyClock()) {
                back.animateLandscapeZoom(isFromEnd = true, spec = snap())
                pinched.animateLandscapeZoom(isFromEnd = false, spec = snap())
            }

            assertEquals(PageZoom(scale = 2f, offset = Offset(x = -50f, y = 0f)), back.shown())
            assertEquals(3f, pinched.scale)
        }

    private fun PageZoomState.shown() = PageZoom(scale = scale, offset = offset)

    private class SteadyClock : MonotonicFrameClock {
        private var nanos = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            nanos += FRAME_NANOS

            return onFrame(nanos)
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
