package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorMatrix
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReaderColorsTest {
    @Test
    fun `brightness keeps the system value when off or at 0`() {
        assertNull(MangaReaderSettings(isCustomBrightness = false, customBrightness = 50).windowBrightness())
        assertNull(MangaReaderSettings(isCustomBrightness = true, customBrightness = 0).windowBrightness())
        assertEquals(0f, MangaReaderSettings(isCustomBrightness = false, customBrightness = -50).dimAlpha())
    }

    @Test
    fun `brightness above 0 sets the window and below 0 dims at the minimum like J2K`() {
        val bright = MangaReaderSettings(isCustomBrightness = true, customBrightness = 100)
        val dim = MangaReaderSettings(isCustomBrightness = true, customBrightness = -75)

        assertEquals(1f, bright.windowBrightness())
        assertEquals(0f, bright.dimAlpha())
        assertEquals(0.01f, dim.windowBrightness())
        // J2K: (75 * 2.56).toInt() = 192 of 255.
        assertEquals(192 / 255f, dim.dimAlpha())
    }

    @Test
    fun `brightness outside J2K's range is clamped`() {
        val settings = MangaReaderSettings(isCustomBrightness = true).with(ColorSettingChange.Brightness(-200))

        assertEquals(-75, settings.customBrightness)
        assertEquals(1f, MangaReaderSettings(isCustomBrightness = true, customBrightness = 300).windowBrightness())
    }

    @Test
    fun `the filter colour shows only when enabled and not transparent`() {
        val argb = 0x80FF0000.toInt()

        assertNull(MangaReaderSettings(isColorFilterEnabled = false, colorFilterValue = argb).filterColor())
        assertNull(MangaReaderSettings(isColorFilterEnabled = true, colorFilterValue = 0x00FF0000).filterColor())
        assertEquals(
            Color(argb),
            MangaReaderSettings(isColorFilterEnabled = true, colorFilterValue = argb).filterColor(),
        )
    }

    @Test
    fun `blend modes follow J2K's color_filter_mode values`() {
        val expected =
            listOf(
                BlendMode.SrcOver,
                BlendMode.Modulate,
                BlendMode.Screen,
                BlendMode.Overlay,
                BlendMode.Lighten,
                BlendMode.Darken,
            )

        assertEquals(expected, (0..5).map { value -> ColorFilterMode.fromPreference(value).blendMode })
        assertEquals(ColorFilterMode.DEFAULT, ColorFilterMode.fromPreference(9))
    }

    @Test
    fun `channels are read and replaced in an ARGB colour`() {
        val color = 0x11223344

        assertEquals(0x11, color.channel(24))
        assertEquals(0x22, color.channel(16))
        assertEquals(0x44, color.channel(0))
        assertEquals(0xFF223344.toInt(), color.withChannel(shift = 24, value = 255))
        assertEquals(0x11AA3344, color.withChannel(shift = 16, value = 0xAA))
    }

    @Test
    fun `no matrix when neither grayscale nor inverted is on`() {
        assertNull(MangaReaderSettings().pageColorMatrix())
    }

    @Test
    fun `grayscale, inverted and both map a pixel as J2K's matrix does`() {
        val pixel = floatArrayOf(200f, 100f, 50f)
        val gray = 0.213f * 200f + 0.715f * 100f + 0.072f * 50f

        assertPixel(
            expected = floatArrayOf(gray, gray, gray),
            settings = MangaReaderSettings(isGrayscale = true),
            pixel = pixel,
        )
        assertPixel(
            expected = floatArrayOf(55f, 155f, 205f),
            settings = MangaReaderSettings(isColorInverted = true),
            pixel = pixel,
        )
        assertPixel(
            expected = floatArrayOf(255f - gray, 255f - gray, 255f - gray),
            settings = MangaReaderSettings(isGrayscale = true, isColorInverted = true),
            pixel = pixel,
        )
    }

    @Test
    fun `colour settings default off and round-trip through J2K's keys`() {
        val preferences = testPreferences()
        val defaults = MangaReaderSettings.read(preferences)
        val changes =
            listOf(
                ColorSettingChange.CustomBrightnessEnabled(isEnabled = true),
                ColorSettingChange.Brightness(value = -20),
                ColorSettingChange.ColorFilterEnabled(isEnabled = true),
                ColorSettingChange.FilterColor(argb = 0x40102030),
                ColorSettingChange.FilterMode(ColorFilterMode.DARKEN),
                ColorSettingChange.Grayscale(isGrayscale = true),
                ColorSettingChange.InvertedColors(isInverted = true),
                ColorSettingChange.Hdr(isHdr = true),
            )

        assertEquals(false, defaults.isCustomBrightness)
        assertEquals(0, defaults.customBrightness)
        assertEquals(false, defaults.isColorFilterEnabled)
        assertEquals(0, defaults.colorFilterValue)
        assertEquals(ColorFilterMode.DEFAULT, defaults.colorFilterMode)
        assertEquals(false, defaults.isGrayscale)
        assertEquals(false, defaults.isColorInverted)
        assertEquals(false, defaults.isHdr)

        changes.forEach { change -> preferences.save(change) }

        assertEquals(
            changes.fold(defaults) { settings, change -> settings.with(change) },
            MangaReaderSettings.read(preferences),
        )
        assertEquals(5, preferences.colorFilterMode().get())
        assertEquals(true, preferences.readerHdr().get())
    }

    private fun assertPixel(
        expected: FloatArray,
        settings: MangaReaderSettings,
        pixel: FloatArray,
    ) {
        val matrix = checkNotNull(settings.pageColorMatrix()) { "a filter is on" }

        assertArrayEquals(expected, matrix.apply(pixel), TOLERANCE)
    }

    private fun ColorMatrix.apply(pixel: FloatArray): FloatArray =
        FloatArray(size = 3) { row ->
            (0..2).sumOf { column -> (this[row, column] * pixel[column]).toDouble() }.toFloat() + this[row, 4]
        }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
