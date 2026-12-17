package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelChapterWindowTest {
    private val chapters = (1..6).map { NovelChapterText(path = "/c$it", title = "Chapter $it", text = "") }

    private fun paths(current: String) = NovelChapterWindow.trimmed(chapters, current).map { it.path }

    @Test
    fun `far chapters are dropped around the current one`() {
        assertEquals(listOf("/c2", "/c3", "/c4", "/c5"), paths("/c3"))
        assertEquals(listOf("/c1", "/c2", "/c3"), paths("/c1"))
        assertEquals(listOf("/c5", "/c6"), paths("/c6"))
    }

    @Test
    fun `an unknown current chapter keeps the window`() {
        assertEquals(chapters.map { it.path }, paths("/missing"))
    }
}
