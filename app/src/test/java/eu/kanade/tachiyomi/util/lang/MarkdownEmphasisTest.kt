package eu.kanade.tachiyomi.util.lang

import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownEmphasisTest {
    @Test
    fun `italics spanning paragraphs are split per paragraph`() {
        val input = "Intro.\n\n*“Let’s get married.”\n\n“I-I'll be counting on you...\"*"
        val expected = "Intro.\n\n*“Let’s get married.”*\n\n*“I-I'll be counting on you...\"*"
        assertEquals(expected, input.emphasisAcrossParagraphs())
    }

    @Test
    fun `bold across three paragraphs`() {
        assertEquals("**a**\n\n**b**\n\n**c**", "**a\n\nb\n\nc**".emphasisAcrossParagraphs())
    }

    @Test
    fun `closed emphasis and unclosed delimiters are left alone`() {
        val closed = "*one*\n\n**two**"
        assertEquals(closed, closed.emphasisAcrossParagraphs())
        val unclosed = "*one\n\ntwo"
        assertEquals(unclosed, unclosed.emphasisAcrossParagraphs())
    }

    @Test
    fun `list bullets and spaced asterisks do not count`() {
        val list = "* item\n* item\n\n5 * 3"
        assertEquals(list, list.emphasisAcrossParagraphs())
    }
}
