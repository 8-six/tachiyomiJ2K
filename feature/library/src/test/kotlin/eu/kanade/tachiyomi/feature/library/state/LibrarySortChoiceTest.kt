package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibrarySortChoiceTest {
    private val reading =
        LibrarySection(
            key = LibraryGroupKey.Category(LibraryCategory(id = 4L, name = "Reading")),
            sorting = LibrarySorting(sort = LibrarySort.UNREAD, isAscending = false),
        )

    private val state =
        LibraryUiState(
            sorting = LibrarySorting(sort = LibrarySort.TITLE, isTitleArticlesRemoved = true),
            sections = listOf(reading, LibrarySection(key = LibraryGroupKey.Category(null))),
        )

    @Test
    fun `categories sort themselves and the rest follow the library sort`() {
        assertEquals(4L, reading.sortTarget())
        assertEquals(LIBRARY_SORT_TARGET, LibrarySection(key = LibraryGroupKey.Category(null)).sortTarget())
        assertEquals(
            LIBRARY_SORT_TARGET,
            LibrarySection(key = LibraryGroupKey.Category(LibraryCategory(id = 0L, name = "Default"))).sortTarget(),
        )
        assertEquals(LIBRARY_SORT_TARGET, LibrarySection(key = LibraryGroupKey.Author("Ishida")).sortTarget())
        assertEquals(LIBRARY_SORT_TARGET, LibrarySection(key = LibraryGroupKey.All).sortTarget())
    }

    @Test
    fun `the sheet shows the sort of its target`() {
        assertEquals(reading.sorting, state.sortingFor(4L))
        assertEquals(state.sorting, state.sortingFor(LIBRARY_SORT_TARGET))
        assertEquals(state.sorting, state.sortingFor(99L))
    }

    @Test
    fun `picking the current sort flips it and another sort starts ascending`() {
        val lastRead = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = true)

        assertEquals(lastRead.copy(isAscending = false), lastRead.picking(LibrarySort.LAST_READ))
        assertEquals(
            LibrarySorting(sort = LibrarySort.SOURCE),
            lastRead.copy(isAscending = false).picking(LibrarySort.SOURCE),
        )
        assertEquals(
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP),
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP).picking(LibrarySort.DRAG_AND_DROP),
        )
    }

    @Test
    fun `a category pick saves the category and other picks keep the library options`() {
        assertEquals(
            LibraryEvent.CategorySortChanged(
                categoryId = 4L,
                sorting = LibrarySorting(sort = LibrarySort.UNREAD, isAscending = true),
            ),
            state.sortEvent(target = 4L, sort = LibrarySort.UNREAD),
        )
        assertEquals(
            LibraryEvent.SortingChanged(
                LibrarySorting(sort = LibrarySort.TITLE, isAscending = false, isTitleArticlesRemoved = true),
            ),
            state.sortEvent(target = LIBRARY_SORT_TARGET, sort = LibrarySort.TITLE),
        )
    }

    @Test
    fun `newest first sorts point the arrow the other way`() {
        assertTrue(LibrarySorting(sort = LibrarySort.TITLE, isAscending = true).isArrowDown)
        assertFalse(LibrarySorting(sort = LibrarySort.TITLE, isAscending = false).isArrowDown)
        assertFalse(LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = true).isArrowDown)
        assertTrue(LibrarySorting(sort = LibrarySort.DATE_FETCHED, isAscending = false).isArrowDown)
    }

    @Test
    fun `only dynamic groupings call drag and drop category`() {
        assertFalse(state.isSortDynamic)
        assertFalse(state.copy(grouping = LibraryGrouping.UNGROUPED).isSortDynamic)
        assertTrue(state.copy(grouping = LibraryGrouping.SOURCE).isSortDynamic)
    }
}
