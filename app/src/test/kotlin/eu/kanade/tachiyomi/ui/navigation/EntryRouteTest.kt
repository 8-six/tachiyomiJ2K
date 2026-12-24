package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.library.LibraryCover
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.manga.state.EntryPreview
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntryRouteTest {
    private val key = WorkKey(sourceId = 1L, path = "/blue")

    @Test
    fun `a library entry gives the page its title and custom cover`() {
        val entry =
            LibraryEntry(
                work = Work(key = key, title = "Blue Period", kind = MediaKind.MANGA, isFavorite = true),
                chapters = emptyList(),
                details =
                    LibraryDetails(
                        cover =
                            LibraryCover(
                                thumbnailUrl = "cover://1",
                                hasCustomCover = true,
                                customCoverRevision = 9L,
                            ),
                    ),
            )

        assertEquals(
            EntryPreview(title = "Blue Period", coverUrl = "cover://1", customCoverRevision = 9L, isFavorite = true),
            entryRoute(key = key, entry = entry).preview(),
        )
    }

    @Test
    fun `a source's result gives its title and thumbnail`() {
        val item = CatalogItem(key = key, title = "Blue Period", kind = MediaKind.MANGA, thumbnailUrl = "cover://1")

        assertEquals(
            EntryPreview(title = "Blue Period", coverUrl = "cover://1"),
            entryRoute(key = key, found = CatalogEntry(item = item, isInLibrary = false)).preview(),
        )
    }

    // The details draw their header, and the cover has where to fly to, before anything is read.
    @Test
    fun `a recents row gives its title and cover`() {
        val work =
            RecentsWork(
                id = 1L,
                key = key,
                title = "Blue Period",
                kind = MediaKind.MANGA,
                coverUrl = "cover://1",
                isFavorite = true,
            )

        assertEquals(
            EntryPreview(title = "Blue Period", coverUrl = "cover://1", isFavorite = true),
            entryRoute(work = work).preview(),
        )
    }

    @Test
    fun `a route without a preview, or with one, is a page of the same work`() {
        val plain = EntryRoute(sourceId = 1L, path = "/blue")

        assertNull(plain.preview())
        assertTrue(plain.isFor(key))
        assertTrue(plain.copy(title = "Blue Period").isFor(key))
        assertFalse(plain.copy(path = "/other").isFor(key))
    }

    // The source of a merged work has no search of its own.
    @Test
    fun `a genre searches the work's source, and every source for a merged work`() {
        val route = EntryRoute(sourceId = 1L, path = "/blue")
        val merged = route.copy(sourceId = MERGED_SOURCE_ID)

        assertEquals(
            SourceRoute(
                sourceId = 1L,
                name = "MangaDex",
                search = SearchHistoryEntry(id = 0L, query = "Drama", sourceId = 1L),
            ),
            searchRoute(route = route, query = "Drama", sourceName = "MangaDex"),
        )
        assertEquals(
            GlobalSearchRoute("Drama"),
            searchRoute(route = merged, query = "Drama", sourceName = "Merged"),
        )
    }
}
