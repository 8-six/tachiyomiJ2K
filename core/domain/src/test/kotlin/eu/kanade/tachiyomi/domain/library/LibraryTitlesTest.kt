package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryTitlesTest {
    private val titles =
        LibraryTitles(
            listOf(
                Work(
                    key = WorkKey(sourceId = 1L, path = "/op"),
                    title = "One Piece",
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
                Work(
                    key = WorkKey(sourceId = 1L, path = "/sl"),
                    title = "Solo Leveling",
                    kind = MediaKind.NOVEL,
                    isFavorite = true,
                ),
            ),
        )

    @Test
    fun `a result from another source with the same title in other case and spaces is a duplicate`() {
        assertTrue(titles.isDuplicate(item(sourceId = 2L, title = " one  piece"), isInLibrary = false))
    }

    @Test
    fun `a result from the same source, in the library or of another kind is not a duplicate`() {
        assertFalse(titles.isDuplicate(item(sourceId = 1L, title = "One Piece"), isInLibrary = false))
        assertFalse(titles.isDuplicate(item(sourceId = 2L, title = "One Piece"), isInLibrary = true))
        assertFalse(titles.isDuplicate(item(sourceId = 2L, title = "Solo Leveling"), isInLibrary = false))
        assertFalse(LibraryTitles.EMPTY.isDuplicate(item(sourceId = 2L, title = "One Piece"), isInLibrary = false))
    }

    private fun item(
        sourceId: Long,
        title: String,
    ): CatalogItem = CatalogItem(key = WorkKey(sourceId = sourceId, path = "/x"), title = title, kind = MediaKind.MANGA)
}
