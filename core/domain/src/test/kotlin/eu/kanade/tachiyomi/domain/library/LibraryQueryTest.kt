package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryQueryTest {
    @Test
    fun `arrange filters, searches, sorts and groups in order`() {
        val mangaA =
            entry(
                key = workKey("/a"),
                title = "Capítulo 10",
                kind = MediaKind.MANGA,
                details =
                    LibraryDetails(
                        content = LibraryContent(tags = listOf("Action")),
                        category = LibraryCategory(1, "Favorites"),
                    ),
                chapters = listOf(chapter("a")),
            )
        val mangaB =
            entry(
                key = workKey("/b"),
                title = "Capítulo 2",
                kind = MediaKind.MANGA,
                details =
                    LibraryDetails(
                        content = LibraryContent(tags = listOf("Action")),
                        category = LibraryCategory(1, "Favorites"),
                    ),
                chapters = listOf(chapter("a")),
            )
        val novel =
            entry(
                key = workKey("/n"),
                title = "Capítulo 3",
                kind = MediaKind.NOVEL,
                details =
                    LibraryDetails(
                        content = LibraryContent(tags = listOf("Action")),
                        category = LibraryCategory(1, "Favorites"),
                    ),
                chapters = listOf(chapter("a", kind = MediaKind.NOVEL)),
            )
        val read =
            entry(
                key = workKey("/read"),
                title = "Capítulo 1",
                details = LibraryDetails(content = LibraryContent(tags = listOf("Action"))),
                chapters = listOf(chapter("a", isRead = true)),
            )
        val query =
            LibraryQuery(
                filter = LibraryFilter(mediaKind = MediaKind.MANGA, unread = UnreadFilter.INCLUDE),
                search = LibrarySearch.parse("capitulo"),
                sorting = LibrarySorting(sort = LibrarySort.TITLE),
                grouping = LibraryGrouping.CATEGORY,
            )

        val groups = query.arrange(listOf(mangaA, mangaB, novel, read))

        assertEquals(1, groups.size)
        assertEquals(LibraryGroupKey.Category(LibraryCategory(1, "Favorites")), groups.single().key)
        assertEquals(listOf("/b", "/a"), groups.single().entries.map { it.key.path })
    }

    @Test
    fun `default query returns every entry sorted by title in one group`() {
        val beta = entry(workKey("/beta"), "Beta")
        val alpha = entry(workKey("/alpha"), "Alpha")

        val groups = LibraryQuery().arrange(listOf(beta, alpha))

        assertEquals(listOf(LibraryGroup(LibraryGroupKey.All, listOf(alpha, beta))), groups)
    }

    @Test
    fun `empty entries return no groups`() {
        assertTrue(LibraryQuery().arrange(emptyList()).isEmpty())
    }

    @Test
    fun `arrange passes manual order to drag and drop`() {
        val alpha = entry(workKey("/alpha"), "Alpha")
        val beta = entry(workKey("/beta"), "Beta")
        val query =
            LibraryQuery(
                sorting = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP),
            )

        val groups =
            query.arrange(listOf(alpha, beta), manualOrder = mapOf(workKey("/alpha") to 1, workKey("/beta") to 0))

        assertEquals(listOf("/beta", "/alpha"), groups.single().entries.map { it.key.path })
    }
}
