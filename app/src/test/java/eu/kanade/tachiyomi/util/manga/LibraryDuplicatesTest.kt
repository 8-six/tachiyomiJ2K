package eu.kanade.tachiyomi.util.manga

import eu.kanade.tachiyomi.data.database.models.MangaImpl
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryDuplicatesTest {
    private fun manga(
        id: Long,
        title: String,
        source: Long,
    ) = MangaImpl().apply {
        this.id = id
        this.title = title
        this.source = source
    }

    @Test
    fun `groups titles ignoring case and extra spaces, once per entry`() {
        val a = manga(1, "One  Piece", 2)
        val b = manga(2, "one piece ", 1)
        val c = manga(3, "Other", 1)
        // The same entry twice, as the library query returns it once per category
        val groups = LibraryDuplicates.group(listOf(a, b, c, a))
        assertEquals(listOf(listOf(2L, 1L)), groups.map { group -> group.map { it.id } })
    }

    @Test
    fun `biggest groups come first`() {
        val list = listOf(manga(1, "B", 1), manga(2, "B", 2), manga(3, "A", 1), manga(4, "A", 2), manga(5, "A", 3))
        assertEquals(listOf("A", "B"), LibraryDuplicates.group(list).map { it.first().title })
    }
}
