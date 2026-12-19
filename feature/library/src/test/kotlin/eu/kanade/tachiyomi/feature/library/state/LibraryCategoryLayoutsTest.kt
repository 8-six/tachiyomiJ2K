package eu.kanade.tachiyomi.feature.library.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryCategoryLayoutsTest {
    @Test
    fun `layouts survive a round trip`() {
        val layouts = mapOf("4" to LibraryLayout.LIST, "tag:a b" to LibraryLayout.COVER_ONLY_GRID)

        assertEquals(layouts, decodeCategoryLayouts(encodeCategoryLayouts(layouts)))
    }

    @Test
    fun `broken lines are skipped`() {
        assertEquals(emptyMap<String, LibraryLayout>(), decodeCategoryLayouts("junk\nx\ty"))
        assertEquals(emptyMap<String, LibraryLayout>(), decodeCategoryLayouts(""))
    }

    @Test
    fun `a category uses its own layout only when the mode is on`() {
        val own = mapOf("4" to LibraryLayout.LIST)
        val off = LibraryDisplaySettings(layout = LibraryLayout.COMPACT_GRID, categoryLayouts = own)
        val on = off.copy(isLayoutPerCategory = true)

        assertEquals(LibraryLayout.COMPACT_GRID, off.layoutFor("4"))
        assertEquals(LibraryLayout.LIST, on.layoutFor("4"))
        assertEquals(LibraryLayout.COMPACT_GRID, on.layoutFor("9"))
    }
}
