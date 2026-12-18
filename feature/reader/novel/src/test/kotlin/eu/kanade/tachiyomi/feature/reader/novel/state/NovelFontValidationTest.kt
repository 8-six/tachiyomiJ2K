package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelFontValidationTest {
    private val trueType = byteArrayOf(0, 1, 0, 0)
    private val openType = "OTTO".encodeToByteArray()

    @Test
    fun `TrueType and OpenType headers with their extensions pass`() {
        assertNull(NovelFontValidation.problem(fileName = "Book.ttf", header = trueType, size = 10_000))
        assertNull(NovelFontValidation.problem(fileName = "Book.OTF", header = openType, size = 10_000))
        assertNull(NovelFontValidation.problem("Mac.ttf", "true".encodeToByteArray(), 10_000))
    }

    @Test
    fun `other types, other headers and oversized files are refused`() {
        assertEquals(NovelFontProblem.UNSUPPORTED_TYPE, NovelFontValidation.problem("Book.woff2", trueType, 10))
        assertEquals(NovelFontProblem.UNSUPPORTED_TYPE, NovelFontValidation.problem("Book", trueType, 10))
        val zip = "PK\u0003\u0004".encodeToByteArray()

        assertEquals(NovelFontProblem.NOT_A_FONT, NovelFontValidation.problem("Book.ttf", zip, 10))
        assertEquals(NovelFontProblem.NOT_A_FONT, NovelFontValidation.problem("Book.ttf", byteArrayOf(0, 1), 2))
        assertEquals(
            NovelFontProblem.TOO_LARGE,
            NovelFontValidation.problem("Book.ttf", trueType, NovelFontValidation.MAX_BYTES + 1),
        )
    }

    @Test
    fun `names are cleaned so the copy stays in the font folder`() {
        assertEquals("My Font_Bold.ttf", NovelFontValidation.fileName("My Font:Bold.TTF"))
        assertEquals("_.._evil.otf", NovelFontValidation.fileName("/../evil.otf"))
        assertEquals("hidden.ttf", NovelFontValidation.fileName(".hidden.ttf"))
        assertFalse('/' in NovelFontValidation.fileName("a/b/c.ttf"))
        assertTrue(NovelFontValidation.isFontName(NovelFontValidation.fileName("Serif.otf")))
    }

    @Test
    fun `the shown name drops the extension and shows underscores as spaces`() {
        assertEquals("My Font Bold", NovelImportedFont(name = "My_Font_Bold.ttf", path = "/f").displayName)
    }
}
