package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelParagraphBreaksTest {
    @Test
    fun `plain text breaks at lone newlines and leaves blank lines alone`() {
        val text = listOf("One", "Two", "", "Three", "").joinToString(separator = "\n")

        assertEquals(listOf(3), NovelParagraphBreaks.find(text = text, document = null))
        assertEquals(emptyList<Int>(), NovelParagraphBreaks.find(text = "\nOnly", document = null))
    }

    @Test
    fun `percent left never reaches zero and an empty chapter is all left`() {
        assertEquals(100, NovelProgress.percentLeft(offset = 0, length = 200))
        assertEquals(60, NovelProgress.percentLeft(offset = 80, length = 200))
        assertEquals(1, NovelProgress.percentLeft(offset = 200, length = 200))
        assertEquals(100, NovelProgress.percentLeft(offset = 5, length = 0))
    }
}
