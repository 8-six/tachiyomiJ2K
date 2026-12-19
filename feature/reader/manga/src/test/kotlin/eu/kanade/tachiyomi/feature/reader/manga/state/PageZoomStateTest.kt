package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageZoomStateTest {
    @Test
    fun `double tap zooms toward the tapped corner within the page and a second one zooms out`() {
        val zoom = PageZoomState()

        zoom.toggle(x = 0f, y = 0f, width = 100f, height = 200f)

        assertEquals(2f, zoom.scale)
        assertEquals(50f, zoom.offsetX)
        assertEquals(100f, zoom.offsetY)

        zoom.toggle(x = 0f, y = 0f, width = 100f, height = 200f)

        assertFalse(zoom.isZoomed)
        assertEquals(0f, zoom.offsetX)
    }

    @Test
    fun `pinch zoom stays between one and four times and a pan stops at the page edge`() {
        val zoom = PageZoomState()

        zoom.zoomBy(factor = 0.5f, width = 100f, height = 100f)
        assertEquals(1f, zoom.scale)

        zoom.zoomBy(factor = 10f, width = 100f, height = 100f)
        assertEquals(4f, zoom.scale)
        assertTrue(zoom.isZoomed)

        assertEquals(150f, zoom.panBy(dx = 500f, dy = 0f, width = 100f, height = 100f))
        assertEquals(0f, zoom.panBy(dx = 10f, dy = 0f, width = 100f, height = 100f))
    }

    @Test
    fun `an eased double tap ends where the instant one does and an instant one needs no frames`() =
        runTest {
            val clock =
                object : MonotonicFrameClock {
                    private var nanos = 0L

                    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                        nanos += FRAME_NANOS

                        return onFrame(nanos)
                    }
                }

            val eased = PageZoomState()
            val instant = PageZoomState()

            withContext(clock) {
                eased.animateToggle(x = 0f, y = 0f, width = 100f, height = 200f, durationMillis = 200)
            }

            instant.animateToggle(x = 0f, y = 0f, width = 100f, height = 200f, durationMillis = 0)

            assertEquals(2f, eased.scale)
            assertEquals(50f, eased.offsetX)
            assertEquals(100f, eased.offsetY)
            assertEquals(2f, instant.scale)
        }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
