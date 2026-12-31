package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.core.data.CategoryDetails
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CategoryRowsTest {
    @Test
    fun `depth counts the parents listed, stops at four and at a cycle`() {
        val chain =
            (1..6).map { level ->
                CategoryRow(
                    id = level.toLong(),
                    name = "$level",
                    details = CategoryDetails(parentName = "${level - 1}".takeIf { level > 1 }),
                )
            }

        val cycle =
            listOf(
                CategoryRow(id = 7L, name = "a", details = CategoryDetails(parentName = "b")),
                CategoryRow(id = 8L, name = "b", details = CategoryDetails(parentName = "a")),
                CategoryRow(id = 9L, name = "c", details = CategoryDetails(parentName = "gone")),
            )

        val depths = CategoryRows(chain + cycle).withDepths().items.map { row -> row.name to row.depth }

        assertEquals(
            listOf("1" to 0, "2" to 1, "3" to 2, "4" to 3, "5" to 4, "6" to 4, "c" to 0, "a" to 0, "b" to 1),
            depths,
        )
    }

    @Test
    fun `a category cannot go inside itself nor inside what it holds`() {
        val rows =
            CategoryRows(
                listOf(
                    CategoryRow(id = 1L, name = "Shounen"),
                    CategoryRow(id = 2L, name = "Reading", details = CategoryDetails(parentName = "Shounen")),
                    CategoryRow(id = 3L, name = "Weekly", details = CategoryDetails(parentName = "Reading")),
                    CategoryRow(id = 4L, name = "Done"),
                ),
            )

        assertEquals(listOf("Done"), rows.parentOptions(rows.items[0]))
        assertEquals(listOf("Shounen", "Done"), rows.parentOptions(rows.items[1]))
        assertEquals(listOf("Shounen", "Reading", "Weekly"), rows.parentOptions(rows.items[3]))
    }
}
