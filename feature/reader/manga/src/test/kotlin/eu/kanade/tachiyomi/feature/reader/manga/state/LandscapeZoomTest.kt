package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LandscapeZoomTest {
    @Test
    fun `a wide page in a portrait viewer fills the height from the zoom start edge`() {
        val left =
            checkNotNull(
                landscapeZoom(
                    viewerWidth = 1000f,
                    viewerHeight = 1500f,
                    imageWidth = 1200,
                    imageHeight = 1000,
                    bias = -1,
                ),
            )
        val right =
            checkNotNull(
                landscapeZoom(
                    viewerWidth = 1000f,
                    viewerHeight = 1500f,
                    imageWidth = 1200,
                    imageHeight = 1000,
                    bias = 1,
                ),
            )
        val centered =
            checkNotNull(
                landscapeZoom(
                    viewerWidth = 1000f,
                    viewerHeight = 1500f,
                    imageWidth = 1200,
                    imageHeight = 1000,
                    bias = 0,
                ),
            )

        assertEquals(1.8f, left.scale, TOLERANCE)
        assertEquals(400f, left.offsetX, TOLERANCE)
        assertEquals(-400f, right.offsetX, TOLERANCE)
        assertEquals(0f, centered.offsetX, TOLERANCE)
    }

    @Test
    fun `the zoom stops at twice the fit scale so a tall screen does not blow the page up`() {
        val target =
            checkNotNull(
                landscapeZoom(
                    viewerWidth = 1000f,
                    viewerHeight = 2000f,
                    imageWidth = 2000,
                    imageHeight = 1500,
                    bias = -1,
                ),
            )

        assertEquals(2f, target.scale, TOLERANCE)
        assertEquals(500f, target.offsetX, TOLERANCE)
    }

    @Test
    fun `a tall page, a landscape viewer and an empty viewer are left alone`() {
        assertNull(
            landscapeZoom(
                viewerWidth = 1000f,
                viewerHeight = 2000f,
                imageWidth = 1000,
                imageHeight = 1500,
                bias = -1,
            ),
        )
        assertNull(
            landscapeZoom(
                viewerWidth = 2000f,
                viewerHeight = 1000f,
                imageWidth = 1200,
                imageHeight = 1000,
                bias = -1,
            ),
        )
        assertNull(
            landscapeZoom(
                viewerWidth = 0f,
                viewerHeight = 2000f,
                imageWidth = 1200,
                imageHeight = 1000,
                bias = -1,
            ),
        )
    }

    private companion object {
        const val TOLERANCE = 0.001f
    }
}
