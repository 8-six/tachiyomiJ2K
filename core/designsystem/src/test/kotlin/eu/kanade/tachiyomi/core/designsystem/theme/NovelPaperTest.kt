package eu.kanade.tachiyomi.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelPaperTest {
    @Test
    fun `every reading theme is readable`() {
        listOf(NovelPapers.Light, NovelPapers.Sepia, NovelPapers.Dark, NovelPapers.Black)
            .forEach { paper -> assertTrue(paper.isReadable) }
    }

    @Test
    fun `close colors are reported as hard to read`() {
        assertFalse(NovelPaper(background = Color.White, text = Color(0xFFDADADA)).isReadable)
        assertFalse(NovelPaper(background = Color.Black, text = Color.Black).isReadable)
    }

    @Test
    fun `contrast follows wcag and does not depend on the order`() {
        assertEquals(21f, contrastRatio(first = Color.Black, second = Color.White), 0.01f)
        assertEquals(21f, contrastRatio(first = Color.White, second = Color.Black), 0.01f)
        assertEquals(1f, contrastRatio(first = Color.Red, second = Color.Red), 0.01f)
    }

    @Test
    fun `the automatic text color is the one that reads best on every offered background`() {
        NovelPapers.CustomBackgrounds.forEach { background ->
            assertTrue(NovelPaper(background = background, text = NovelPapers.textFor(background)).isReadable)
        }

        // Under half the luminance of white, where dark text still reads better than light text.
        assertEquals(NovelPapers.Light.text, NovelPapers.textFor(Color(0xFFB0B0B0)))
    }

    @Test
    fun `hex codes read back, with or without the hash`() {
        assertEquals("#F4ECD8", Color(0xFFF4ECD8).toHex())
        assertEquals("#000001", Color(0xFF000001).toHex())
        assertEquals(Color(0xFFF4ECD8), parseHexColor("#f4ecd8"))
        assertEquals(Color(0xFFF4ECD8), parseHexColor(" F4ECD8 "))
    }

    @Test
    fun `anything but six hex digits is no color`() {
        listOf("", "#", "#FFF", "#GGGGGG", "#-12345", "+12345", "#FF112233").forEach { text ->
            assertNull(parseHexColor(text))
        }
    }
}
