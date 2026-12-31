package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedCategoriesTest {
    @Test
    fun `two categories of one name are one, with the manga sort and both rows`() {
        val shared =
            sharedCategories(
                manga = listOf(category(id = 1L, name = "Reading", order = 0, sort = 'b')),
                novels = listOf(category(id = 2L, name = "reading", order = 5, sort = 'a')),
            )

        val reading = shared.single()

        assertEquals("Reading", reading.name)
        assertEquals('b', reading.mangaSort)
        assertEquals(setOf(1L, 2L), reading.ids)
        assertEquals(0, reading.order)
    }

    @Test
    fun `no two categories share a place`() {
        val shared =
            sharedCategories(
                manga =
                    listOf(
                        category(id = 1L, name = "Reading", order = 0),
                        category(id = 2L, name = "Later", order = 1),
                    ),
                novels = listOf(category(id = 3L, name = "Novels", order = 0)),
            )

        assertEquals(listOf("Reading", "Novels", "Later"), shared.map { category -> category.name })
        assertEquals(listOf(0, 1, 2), shared.map { category -> category.order })
    }

    private fun category(
        id: Long,
        name: String,
        order: Int,
        sort: Char? = null,
    ): LibraryCategory = LibraryCategory(id = id, name = name, order = order, mangaSort = sort)
}
