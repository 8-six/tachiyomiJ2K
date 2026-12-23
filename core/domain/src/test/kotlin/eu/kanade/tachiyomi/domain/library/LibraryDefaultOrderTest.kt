package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryDefaultOrderTest {
    private val library = LibrarySorting(sort = LibrarySort.TITLE, isAscending = false)

    @Test
    fun `its own sort wins over a dragged order`() {
        val order =
            LibraryDefaultOrder(
                mangaSort = LibrarySort.UNREAD.categoryValue(isAscending = true),
                manualOrder = mapOf(WorkKey(sourceId = 1L, path = "/a") to 0),
            )

        assertEquals(library.copy(sort = LibrarySort.UNREAD, isAscending = true), order.sorting(library))
    }

    @Test
    fun `a dragged order sorts by hand`() {
        val order = LibraryDefaultOrder(manualOrder = mapOf(WorkKey(sourceId = 1L, path = "/a") to 0))

        assertEquals(library.copy(sort = LibrarySort.DRAG_AND_DROP, isAscending = true), order.sorting(library))
    }

    @Test
    fun `with neither it follows the library sort`() {
        assertEquals(library, LibraryDefaultOrder().sorting(library))
    }
}
