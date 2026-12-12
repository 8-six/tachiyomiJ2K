package eu.kanade.tachiyomi.ui.category

import eu.kanade.tachiyomi.data.database.models.CategoryImpl
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorySorterTest {
    private fun category(
        id: Int,
        name: String,
        parent: Int = 0,
        added: Long = 0,
        modified: Long = 0,
    ) = CategoryImpl().apply {
        this.id = id
        this.name = name
        parentId = parent
        dateAdded = added
        dateModified = modified
    }

    private val list =
        listOf(
            category(1, "beta", added = 30),
            category(2, "Alpha", added = 10, modified = 50),
            category(3, "zeta child", parent = 2, added = 40),
            category(4, "a child", parent = 2, added = 20),
        )

    @Test
    fun `subcategories stay under their parent, sorted among themselves`() {
        assertEquals(
            listOf("Alpha", "a child", "zeta child", "beta"),
            CategorySorter.sorted(list, CategorySortMode.NameAscending).map { it.name },
        )
        assertEquals(
            listOf("beta", "Alpha", "zeta child", "a child"),
            CategorySorter.sorted(list, CategorySortMode.NameDescending).map { it.name },
        )
    }

    @Test
    fun `dates sort, unknown dates fall back to creation order`() {
        assertEquals(listOf(1, 2, 3, 4), CategorySorter.sorted(list, CategorySortMode.DateAddedNewest).map { it.id })
        val unknown = listOf(category(5, "e"), category(3, "c"), category(4, "d"))
        assertEquals(listOf(3, 4, 5), CategorySorter.sorted(unknown, CategorySortMode.DateAddedOldest).map { it.id })
        // Modified falls back to added when never modified: Alpha (50) before beta (30)
        assertEquals(listOf(2, 3, 4, 1), CategorySorter.sorted(list, CategorySortMode.DateModifiedNewest).map { it.id })
    }

    @Test
    fun `a parent cycle doesn't drop categories`() {
        val cycle = listOf(category(1, "a", parent = 2), category(2, "b", parent = 1))
        assertEquals(2, CategorySorter.sorted(cycle, CategorySortMode.NameAscending).size)
    }
}
