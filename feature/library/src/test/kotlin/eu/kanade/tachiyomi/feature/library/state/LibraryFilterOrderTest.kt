package eu.kanade.tachiyomi.feature.library.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryFilterOrderTest {
    @Test
    fun `the default order uses the j2k letters in j2k order`() {
        assertEquals("urdcmbt", filterOrderToStored(LibraryFilterItem.DEFAULT_ORDER))
        assertEquals(LibraryFilterItem.DEFAULT_ORDER, filterOrderFromStored("urdcmbt"))
    }

    @Test
    fun `stored order drops unknown and duplicate letters and appends missing groups`() {
        val expected =
            listOf(
                LibraryFilterItem.TRACKED,
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.SERIES_TYPE,
                LibraryFilterItem.BOOKMARKED,
            )

        assertEquals(expected, filterOrderFromStored("trudxxu"))
        assertEquals(LibraryFilterItem.DEFAULT_ORDER, filterOrderFromStored(""))
        assertEquals(LibraryFilterItem.DEFAULT_ORDER, filterOrderFromStored("xyz"))
        assertEquals("trudcmb", filterOrderToStored(expected))
    }

    @Test
    fun `moving an item trades places and ignores out of range moves`() {
        val order = LibraryFilterItem.DEFAULT_ORDER

        assertEquals(
            listOf(
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.SERIES_TYPE,
                LibraryFilterItem.BOOKMARKED,
                LibraryFilterItem.TRACKED,
            ),
            order.moved(from = 0, to = 2),
        )
        assertEquals(order, order.moved(from = 0, to = 0))
        assertEquals(order, order.moved(from = -1, to = 2))
        assertEquals(order, order.moved(from = 0, to = order.size))
    }

    @Test
    fun `the reducer stores a new filter order`() {
        val order = LibraryFilterItem.DEFAULT_ORDER.reversed()
        val state = LibraryUiState().reduce(LibraryEvent.FilterOrderChanged(order))

        assertEquals(order, state.filterOrder)
    }
}
