package eu.kanade.tachiyomi.novel.text

import eu.kanade.tachiyomi.ui.reader.novel.NovelAutoScroll
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support, phase 10
class NovelReaderToolsTest {
    @Test
    fun `search ignores case and accents and maps back to the text`() {
        val text = "A AÇÃO começou. Depois, outra ação; e a acao final."
        val search = NovelTextSearch(text)
        val matches = search.find("acao")
        assertEquals(3, matches.size)
        assertEquals(listOf("AÇÃO", "ação", "acao"), matches.map { text.substring(it.start, it.end) })
        assertEquals(
            listOf("acao", "acao"),
            search.find("AÇÃO ").take(2).map { NovelTextSearch.foldString(text.substring(it.start, it.end)) },
        )
        assertTrue(search.find("   ").isEmpty())
        assertTrue(search.find("xyz").isEmpty())
        assertEquals(2, search.find("a", limit = 2).size)
    }

    @Test
    fun `search finds decomposed accents and japanese`() {
        val decomposed = "café e cafe"
        val matches = NovelTextSearch(decomposed).find("café")
        assertEquals(2, matches.size)
        assertEquals("café", decomposed.substring(matches[0].start, matches[0].end).let { if (it.length == 4) "$it́" else it })
        val japanese = "彼は日本語の本を読んだ。日本語は難しい。"
        assertEquals(listOf(2, 12), NovelTextSearch(japanese).find("日本語").map { it.start })
    }

    @Test
    fun `snippets cut at spaces and mark the match`() {
        val text = "um dois tres quatro cinco seis sete oito nove dez onze doze treze catorze quinze dezesseis"
        val search = NovelTextSearch(text)
        val match = search.find("oito").single()
        val snippet = search.snippet(match, radius = 12)
        assertEquals("oito", snippet.text.substring(snippet.matchStart, snippet.matchEnd))
        assertTrue(snippet.text.startsWith("…"))
        assertTrue(snippet.text.endsWith("…"))
        assertEquals("…seis sete oito nove dez…", snippet.text)
        val start = search.snippet(search.find("um").first(), radius = 5)
        assertEquals("um dois…", start.text)
        assertEquals(0, start.matchStart)
    }

    @Test
    fun `bionic bolds the first half of each word`() {
        assertArrayEquals(intArrayOf(0, 1, 3, 4, 6, 9), NovelBionic.boldRanges("Eu ia lendo"))
        assertArrayEquals(intArrayOf(0, 4, 9, 10), NovelBionic.boldRanges("Leitura, a"))
        assertArrayEquals(intArrayOf(), NovelBionic.boldRanges("日本語の本 — !"))
        assertArrayEquals(intArrayOf(0, 2), NovelBionic.boldRanges("Ação"))
        assertEquals(1, NovelBionic.boldLength(1))
        assertEquals(1, NovelBionic.boldLength(3))
        assertEquals(2, NovelBionic.boldLength(4))
        assertEquals(5, NovelBionic.boldLength(9))
    }

    @Test
    fun `auto scroll carries fractions and caps long frames`() {
        val scroll = NovelAutoScroll(4)
        assertEquals(12f, scroll.dpPerSecond)
        assertEquals(60_000L, scroll.pageMillis)
        // 12 dp/s at density 1 and 60 fps: 0.2 px a frame, 12 px a second
        val total = (1..60).sumOf { scroll.pixels(16_666_667, 1f) }
        assertTrue(total in 11..12)
        assertEquals(1, NovelAutoScroll(4).pixels(5_000_000_000, 1f))
        assertEquals(NovelAutoScroll.MAX_SPEED, NovelAutoScroll(99).speed)
        assertEquals(NovelAutoScroll.MIN_SPEED, NovelAutoScroll(0).speed)
    }

    @Test
    fun `selection picks words and extends both ways`() {
        val text = "Bai Xiaochun olhou, pensativo. Fim"
        assertEquals(4 to 12, NovelSelection.wordAt(text, 6))
        assertEquals(4 to 29, NovelSelection.extend(text, 4 to 12, 22))
        assertEquals(0 to 12, NovelSelection.extend(text, 4 to 12, 1))
        // A space or punctuation alone stays one character
        assertEquals(3 to 4, NovelSelection.wordAt(text, 3))
        assertEquals(4 to 12, NovelSelection.trim(text, 3, 13))
        assertEquals(0 to 0, NovelSelection.wordAt("", 5))
        assertEquals(31 to 34, NovelSelection.wordAt(text, 99))
    }
}
