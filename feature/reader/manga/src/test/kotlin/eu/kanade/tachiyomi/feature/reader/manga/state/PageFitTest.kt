package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PageFitTest {
    private val portrait = Size(width = 1000f, height = 2000f)

    @Test
    fun `fit width fills the width and starts a taller page at its top`() {
        val fit = fitted(image = Size(width = 500f, height = 2000f), scale = PageScale.FIT_WIDTH)

        // Fit-screen draws it 500 wide, half of the viewer, so it is zoomed twice and 2000 px of it stay hidden.
        assertEquals(Size(width = 500f, height = 2000f), fit.content)
        assertEquals(PageZoom(scale = 2f, offset = Offset(x = 0f, y = 1000f)), fit.start)
    }

    @Test
    fun `fit height fills the height and starts a wider page at the zoom start side`() {
        val image = Size(width = 2000f, height = 2000f)
        val left = fitted(image = image, scale = PageScale.FIT_HEIGHT, bias = -1)
        val right = fitted(image = image, scale = PageScale.FIT_HEIGHT, bias = 1)

        assertEquals(PageZoom(scale = 2f, offset = Offset(x = 500f, y = 0f)), left.start)
        assertEquals(PageZoom(scale = 2f, offset = Offset(x = -500f, y = 0f)), right.start)
    }

    @Test
    fun `the original size keeps a small page small and centered`() {
        val fit = fitted(image = Size(width = 250f, height = 250f), scale = PageScale.ORIGINAL)

        assertEquals(PageZoom(scale = 0.25f, offset = Offset.Zero), fit.start)
    }

    @Test
    fun `smart fit fills the width with a tall page and the height with a wide one`() {
        val tall = fitted(image = Size(width = 500f, height = 2000f), scale = PageScale.SMART_FIT)
        val wide = fitted(image = Size(width = 2000f, height = 1000f), scale = PageScale.SMART_FIT, bias = -1)

        assertEquals(2f, tall.start.scale)
        assertEquals(PageZoom(scale = 4f, offset = Offset(x = 1500f, y = 0f)), wide.start)
    }

    @Test
    fun `a wide page opens whole in a portrait viewer and then fills the height, up to twice its size`() {
        val page = Size(width = 2000f, height = 1250f)
        val narrower = Size(width = 1000f, height = 800f)

        assertEquals(1f, landscape(image = page).start.scale)
        assertEquals(PageZoom(scale = 2f, offset = Offset(x = 500f, y = 0f)), landscape(image = page).landscape)
        assertEquals(1.5f, landscape(image = narrower, viewer = Size(width = 1000f, height = 1200f)).landscape?.scale)
    }

    @Test
    fun `a tall page and a landscape viewer are left at fit-screen`() {
        assertNull(landscape(image = Size(width = 1000f, height = 1500f)).landscape)
        assertNull(
            landscape(
                image = Size(width = 1200f, height = 1000f),
                viewer = Size(width = 2000f, height = 1000f),
            ).landscape,
        )
    }

    private fun fitted(
        image: Size,
        scale: PageScale,
        bias: Int = 0,
    ): PageFit = pageFit(viewer = portrait, image = image, scale = scale, bias = bias, isLandscapeZoomed = false)

    private fun landscape(
        image: Size,
        viewer: Size = portrait,
    ): PageFit =
        pageFit(viewer = viewer, image = image, scale = PageScale.FIT_SCREEN, bias = -1, isLandscapeZoomed = true)
}
