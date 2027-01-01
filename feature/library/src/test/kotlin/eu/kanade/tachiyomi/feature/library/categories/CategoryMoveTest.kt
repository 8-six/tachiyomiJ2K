package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryDetails
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryMoveTest {
    // a, with a1 and a2 (which holds a21), then b with b1, then c.
    private val rows = rows("a", "a1<a", "a2<a", "a21<a2", "b", "b1<b", "c")

    @Test
    fun `a parent takes its subcategories past a sibling, both ways`() {
        val down = rows.moving(from = 0, to = 4)
        val up = rows.moving(from = 6, to = 0)

        assertEquals("b b1 a a1 a2 a21 c", down.names())
        assertEquals("c a a1 a2 a21 b b1", up.names())
    }

    @Test
    fun `a place under a sibling counts as the sibling`() {
        assertEquals("b b1 a a1 a2 a21 c", rows.moving(from = 0, to = 5).names())
        assertEquals("a a2 a21 a1 b b1 c", rows.moving(from = 1, to = 3).names())
    }

    @Test
    fun `a place outside the siblings changes nothing`() {
        assertEquals(rows, rows.moving(from = 1, to = 4))
        assertEquals(rows, rows.moving(from = 0, to = 2))
        assertEquals(rows, rows.moving(from = 3, to = 1))
    }

    @Test
    fun `screen readers step over a sibling's whole family`() {
        assertEquals(4, rows.siblingIndex(index = 0, step = 1))
        assertEquals(0, rows.siblingIndex(index = 4, step = -1))
        assertEquals(1, rows.siblingIndex(index = 2, step = -1))
        assertEquals(null, rows.siblingIndex(index = 3, step = 1))
        assertEquals(null, rows.siblingIndex(index = 0, step = -1))
    }

    @Test
    fun `a drag trades only past a sibling's whole family`() {
        val order = CategoryOrder(CategoryRows(rows))
        val tradesOf = { from: Long -> rows.map { row -> row.id }.filter { to -> order.canTrade(from, to) } }

        // Down that is past the family's last row, and up past the sibling itself; never past its own rows.
        assertEquals(listOf(5L, 6L), tradesOf(0))
        assertEquals(listOf(0L, 6L), tradesOf(4))
        assertEquals(listOf(0L, 4L), tradesOf(6))
        assertEquals(listOf(3L), tradesOf(1))
        assertEquals(emptyList<Long>(), tradesOf(3))
    }

    @Test
    fun `a missing parent leaves the category among the top ones`() {
        val orphan = rows("a", "x<gone", "b")

        assertEquals("x a b", orphan.moving(from = 1, to = 0).names())
    }

    private fun rows(vararg categories: String): List<CategoryRow> =
        categories.mapIndexed { index, entry ->
            val parent = entry.substringAfter('<', "").ifEmpty { null }

            CategoryRow(
                id = index.toLong(),
                name = entry.substringBefore('<'),
                details = CategoryDetails(parentName = parent),
            )
        }

    private fun List<CategoryRow>.names(): String = joinToString(" ") { row -> row.name }
}
