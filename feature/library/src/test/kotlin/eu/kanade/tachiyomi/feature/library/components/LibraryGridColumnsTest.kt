package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LibraryGridColumnsTest {
    @Test
    fun `default grid size gives three columns on a phone`() {
        assertEquals(3, libraryGridColumns(widthDp = 360f, gridSize = 1f))
    }

    @Test
    fun `larger grid size gives fewer and wider columns`() {
        assertEquals(2, libraryGridColumns(widthDp = 360f, gridSize = 1.5f))
        assertEquals(1, libraryGridColumns(widthDp = 360f, gridSize = 3f))
    }

    @Test
    fun `smaller grid size and wide screens give more columns`() {
        assertEquals(4, libraryGridColumns(widthDp = 360f, gridSize = 0f))
        assertEquals(7, libraryGridColumns(widthDp = 1000f, gridSize = 1f))
    }

    @Test
    fun `a very narrow width still gets one column`() {
        assertEquals(1, libraryGridColumns(widthDp = 20f, gridSize = 1f))
    }

    @Test
    fun `uniform grid ignores the stored cover ratio`() {
        assertEquals(UNIFORM_COVER_ASPECT, coverAspectRatio(storedRatio = 2f, isUniform = true))
        assertEquals(UNIFORM_COVER_ASPECT, coverAspectRatio(storedRatio = null, isUniform = false))
    }

    @Test
    fun `staggered grid turns the stored height ratio into a width ratio`() {
        assertEquals(0.5f, coverAspectRatio(storedRatio = 2f, isUniform = false))
        assertEquals(0.3f, coverAspectRatio(storedRatio = 10f, isUniform = false))
    }

    @Test
    fun `author text joins author and artist without repeats`() {
        val entry =
            LibraryEntryItem(
                id = 1L,
                key = WorkKey(sourceId = 1L, path = "/a"),
                title = "Blue Period",
                kind = MediaKind.MANGA,
                author = "Tsubasa Yamaguchi",
                artist = "Tsubasa Yamaguchi, Assistant",
            )

        assertEquals("Tsubasa Yamaguchi, Assistant", entry.authorText())
        assertNull(entry.copy(author = " ", artist = null).authorText())
    }
}
