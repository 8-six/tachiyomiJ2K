package eu.kanade.tachiyomi.ui.reader.settings

import eu.kanade.tachiyomi.ui.reader.settings.ReaderColorMatrix.PRESET_DARK_PAGES
import eu.kanade.tachiyomi.ui.reader.settings.ReaderColorMatrix.PRESET_NONE
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderColorMatrixTest {
    private fun pixel(
        preset: Int = PRESET_NONE,
        contrast: Int = 0,
        grayscale: Boolean = false,
        inverted: Boolean = false,
        rgb: FloatArray,
    ) = ReaderColorMatrix.apply(ReaderColorMatrix.build(grayscale, inverted, preset, contrast), rgb[0], rgb[1], rgb[2])

    @Test
    fun `no filter leaves pixels unchanged and needs no layer paint`() {
        assertFalse(ReaderColorMatrix.isActive(false, false, PRESET_NONE, 0))
        assertArrayEquals(floatArrayOf(10f, 120f, 240f), pixel(rgb = floatArrayOf(10f, 120f, 240f)), 0.01f)
    }

    @Test
    fun `inversion alone matches the old matrix`() {
        assertArrayEquals(floatArrayOf(245f, 135f, 15f), pixel(inverted = true, rgb = floatArrayOf(10f, 120f, 240f)), 0.01f)
    }

    @Test
    fun `dark pages turn white black and keep a red red`() {
        assertTrue(ReaderColorMatrix.isActive(false, false, PRESET_DARK_PAGES, 0))
        val white = pixel(PRESET_DARK_PAGES, rgb = floatArrayOf(255f, 255f, 255f))
        assertArrayEquals(floatArrayOf(0f, 0f, 0f), white, 1f)
        val red = pixel(PRESET_DARK_PAGES, rgb = floatArrayOf(255f, 0f, 0f))
        assertTrue("red stays the strongest channel: ${red.toList()}", red[0] > red[1] && red[0] > red[2])
    }

    @Test
    fun `contrast keeps mid grey and spreads the rest`() {
        assertArrayEquals(floatArrayOf(128f, 128f, 128f), pixel(contrast = 50, rgb = floatArrayOf(128f, 128f, 128f)), 0.01f)
        val dark = pixel(contrast = 50, rgb = floatArrayOf(64f, 64f, 64f))
        assertTrue(dark[0] < 64f)
        val flatter = pixel(contrast = -50, rgb = floatArrayOf(64f, 64f, 64f))
        assertTrue(flatter[0] > 64f)
    }
}
