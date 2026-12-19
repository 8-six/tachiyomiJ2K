package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryFilterGroupTest {
    @Test
    fun `the first choice includes and the second excludes`() {
        val filter = LibraryFilterGroup.DOWNLOADED.pick(LibraryFilter(), choice = 1)

        assertEquals(FilterState.EXCLUDE, filter.downloaded)
        assertEquals(1, LibraryFilterGroup.DOWNLOADED.choiceIn(filter))
        assertEquals(FilterState.INCLUDE, LibraryFilterGroup.TRACKED.pick(filter, choice = 0).tracked)
    }

    @Test
    fun `picking nothing clears the group`() {
        val filter = LibraryFilter(completed = FilterState.INCLUDE, bookmarked = FilterState.EXCLUDE)

        val cleared = LibraryFilterGroup.COMPLETED.pick(filter, choice = NO_FILTER_CHOICE)

        assertEquals(FilterState.IGNORE, cleared.completed)
        assertEquals(FilterState.EXCLUDE, cleared.bookmarked)
        assertEquals(NO_FILTER_CHOICE, LibraryFilterGroup.COMPLETED.choiceIn(cleared))
    }

    @Test
    fun `the unread groups share one filter like j2k`() {
        val unread = LibraryFilterGroup.UNREAD.pick(LibraryFilter(), choice = 0)
        val started = LibraryFilterGroup.UNREAD_PROGRESS.pick(unread, choice = 1)

        assertEquals(UnreadFilter.INCLUDE, unread.unread)
        assertEquals(UnreadFilter.UNREAD_AND_STARTED, started.unread)
        assertEquals(NO_FILTER_CHOICE, LibraryFilterGroup.UNREAD.choiceIn(started))
        assertEquals(1, LibraryFilterGroup.UNREAD_PROGRESS.choiceIn(started))
    }

    @Test
    fun `clearing an empty unread group keeps its sibling`() {
        val read = LibraryFilter(unread = UnreadFilter.EXCLUDE)

        assertEquals(read, LibraryFilterGroup.UNREAD_PROGRESS.pick(read, choice = NO_FILTER_CHOICE))
    }
}
