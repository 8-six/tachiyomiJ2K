package eu.kanade.tachiyomi.ui.reader.novel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support, phase 6
class NovelReaderThemeTest {
    private val dark = 0xFF1F1F1F.toInt()
    private val light = 0xFFE6E6E6.toInt()

    @Test
    fun `text color follows the background's lightness`() {
        assertEquals(dark, NovelReaderTheme.textFor(0xFFFFFFFF.toInt()))
        assertEquals(dark, NovelReaderTheme.textFor(0xFFF4ECD8.toInt()))
        assertEquals(light, NovelReaderTheme.textFor(0xFF000000.toInt()))
        assertEquals(light, NovelReaderTheme.textFor(0xFF1B2430.toInt()))
    }

    @Test
    fun `every preset and swatch reads with enough contrast`() {
        NovelReaderTheme.entries.filter { it.background != 0 }.forEach {
            assertTrue(
                "${it.name}: ${NovelReaderTheme.contrast(it.text, it.background)}",
                NovelReaderTheme.contrast(it.text, it.background) >= 7.0,
            )
        }
        NovelReaderTheme.SWATCHES.forEach { background ->
            val contrast = NovelReaderTheme.contrast(NovelReaderTheme.textFor(background), background)
            assertTrue("${NovelReaderTheme.hex(background)}: $contrast", contrast >= 4.5)
        }
    }

    @Test
    fun `contrast matches WCAG`() {
        assertEquals(21.0, NovelReaderTheme.contrast(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        assertEquals(1.0, NovelReaderTheme.contrast(0xFF777777.toInt(), 0xFF777777.toInt()), 0.0001)
        assertTrue(NovelReaderTheme.isLight(0xFFFAFAFA.toInt()))
        assertFalse(NovelReaderTheme.isLight(0xFF1E1E1E.toInt()))
    }

    @Test
    fun `hex codes`() {
        assertEquals(0xFFF4ECD8.toInt(), NovelReaderTheme.parseHex("#F4ECD8"))
        assertEquals(0xFF00FF00.toInt(), NovelReaderTheme.parseHex(" 00ff00 "))
        assertNull(NovelReaderTheme.parseHex("#FFF"))
        assertNull(NovelReaderTheme.parseHex("#GGGGGG"))
        assertNull(NovelReaderTheme.parseHex(""))
        assertEquals("#F4ECD8", NovelReaderTheme.hex(0xFFF4ECD8.toInt()))
    }

    @Test
    fun `theme preference values are stable`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6), NovelReaderTheme.entries.map { it.prefValue })
        assertEquals(NovelReaderTheme.APP, NovelReaderTheme.fromPreference(99))
    }
}
