package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryScrollKind
import eu.kanade.tachiyomi.feature.library.components.scrollKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibraryCategoryLayoutsTest {
    @Test
    fun `layouts survive a round trip`() {
        val layouts = mapOf("category:4" to LibraryLayout.LIST, "tag:a b" to LibraryLayout.COVER_ONLY_GRID)

        assertEquals(layouts, decodeCategoryLayouts(encodeCategoryLayouts(layouts)))
    }

    @Test
    fun `a category keeps its layout when it is renamed, moved or sorted`() {
        val before = LibraryCategory(id = 4, name = "Reading", order = 1, mangaSort = 'a')
        val after = before.copy(name = "Later (old)", order = 2, mangaSort = 'b')
        val stored = encodeCategoryLayouts(mapOf(section(before).sectionId() to LibraryLayout.LIST))

        assertEquals(LibraryLayout.LIST, decodeCategoryLayouts(stored)[section(after).sectionId()])
    }

    @Test
    fun `a layout stored under the category's description is found again`() {
        val category = LibraryCategory(id = 4, name = "Later (old)", order = 2, mangaSort = 'b')
        val described =
            listOf(category, null).associate { shown -> "${LibraryGroupKey.Category(shown)}" to LibraryLayout.LIST }

        assertEquals(
            setOf(section(category).sectionId(), section(null).sectionId()),
            decodeCategoryLayouts(encodeCategoryLayouts(described)).keys,
        )
    }

    @Test
    fun `a layout stored under the category's number alone is found again`() {
        val category = LibraryCategory(id = 4, name = "Reading", order = 1, mangaSort = 'a')
        val stored =
            mapOf(
                "4" to LibraryLayout.LIST,
                "category:5" to LibraryLayout.LIST,
                "5" to LibraryLayout.COVER_ONLY_GRID,
            )
        val layouts = decodeCategoryLayouts(encodeCategoryLayouts(stored))

        assertEquals(LibraryLayout.LIST, layouts[section(category).sectionId()])
        assertEquals(LibraryLayout.LIST, layouts["category:5"])
    }

    private fun section(category: LibraryCategory?) = LibrarySection(key = LibraryGroupKey.Category(category))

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

    @Test
    fun `categories with layouts of their own still share a staggered grid`() {
        val display =
            LibraryDisplaySettings(isUniformGrid = false, isStaggeredGrid = true, isLayoutPerCategory = true)

        assertEquals(LibraryScrollKind.STAGGERED, model(display).scrollKind())
        assertEquals(LibraryScrollKind.GRID, model(display.copy(isUniformGrid = true)).scrollKind())
        assertEquals(
            LibraryScrollKind.LIST,
            model(display.copy(layout = LibraryLayout.LIST, isLayoutPerCategory = false)).scrollKind(),
        )
    }

    private fun model(display: LibraryDisplaySettings) =
        LibraryGridModel(sections = emptyList(), display = display, coverRatios = emptyMap(), isHeaderShown = true)
}
