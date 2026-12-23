package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenEntryFromReaderTest {
    private val key = WorkKey(sourceId = 1L, path = "/book")
    private val entry = EntryRoute(sourceId = 1L, path = "/book")
    private val reader = NovelReaderRoute(sourceId = 1L, path = "/book", chapterPath = "/c1")

    @Test
    fun `a reader opened from its details goes back to them`() {
        val stack = NavBackStack<NavKey>(entry, reader)

        stack.openEntryFromReader(key)

        assertEquals(listOf<NavKey>(entry), stack.toList())
    }

    @Test
    fun `details opened with a preview are the same details`() {
        val shown = entry.copy(title = "Book", isFavorite = true)
        val stack = NavBackStack<NavKey>(shown, reader)

        stack.openEntryFromReader(key)

        assertEquals(listOf<NavKey>(shown), stack.toList())
    }

    @Test
    fun `a reader opened from a list opens the details over itself`() {
        val other = EntryRoute(sourceId = 1L, path = "/other")
        val stack = NavBackStack<NavKey>(other, reader)

        stack.openEntryFromReader(key)

        assertEquals(listOf<NavKey>(other, reader, entry), stack.toList())
    }

    @Test
    fun `the manga reader goes back to its details instead of stacking them again`() {
        val manga = MangaReaderRoute(sourceId = 1L, path = "/book", chapterPath = "/c1")
        val stack = NavBackStack<NavKey>(entry, manga)

        stack.openEntryFromReader(key)

        assertEquals(listOf<NavKey>(entry), stack.toList())
    }
}
