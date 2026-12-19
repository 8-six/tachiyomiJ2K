package eu.kanade.tachiyomi.feature.reader.novel.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NovelProgressTest {
    @Test
    fun `percent follows the offset and stays in range`() {
        assertEquals(0, NovelProgress.percent(offset = 0L, length = 200))
        assertEquals(25, NovelProgress.percent(offset = 50L, length = 200))
        assertEquals(100, NovelProgress.percent(offset = 400L, length = 200))
        assertEquals(0, NovelProgress.percent(offset = -3L, length = 200))
        assertEquals(0, NovelProgress.percent(offset = 10L, length = 0))
    }

    @Test
    fun `a slider fraction maps back to an offset`() {
        assertEquals(100L, NovelProgress.offsetOf(fraction = 0.5f, length = 200))
        assertEquals(200L, NovelProgress.offsetOf(fraction = 2f, length = 200))
        assertEquals(0L, NovelProgress.offsetOf(fraction = -1f, length = 200))
        assertEquals(0L, NovelProgress.offsetOf(fraction = 0.5f, length = 0))
    }
}
