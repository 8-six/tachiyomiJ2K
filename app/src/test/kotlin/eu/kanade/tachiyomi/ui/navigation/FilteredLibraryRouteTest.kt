package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FilteredLibraryRouteTest {
    @Test
    fun `a saved route brings its scope back`() {
        val scope =
            LibraryScope(
                statuses = setOf(PublicationStatus.COMPLETED),
                seriesTypes = setOf(SeriesType.MANHWA),
                sourceIds = setOf(5L),
                languageTags = setOf(""),
                categoryIds = setOf(LibraryScope.NO_CATEGORY),
                tags = listOf("Drama"),
                tracked = FilterState.INCLUDE,
                trackerId = 2L,
                score = LibraryScope.NOT_RATED,
                startYear = 2024,
                chapters = 201..Int.MAX_VALUE,
            )
        val saved =
            Json.encodeToString(FilteredLibraryRoute.serializer(), FilteredLibraryRoute(title = "Drama", scope = scope))
        val restored = Json.decodeFromString(FilteredLibraryRoute.serializer(), saved)

        assertEquals("Drama", restored.title)
        assertEquals(scope, restored.toScope())
    }

    @Test
    fun `only a work opened right from a filtered library counts as opened from it`() {
        val library = LibraryRoute(kind = MediaKind.MANGA)
        val filtered = FilteredLibraryRoute(title = "Drama")
        val first = EntryRoute(sourceId = 1L, path = "/a")
        val second = EntryRoute(sourceId = 1L, path = "/b")

        assertTrue(listOf(library, filtered, first).isOpenedFromFilteredLibrary(first))
        assertFalse(listOf(library, filtered, first, second).isOpenedFromFilteredLibrary(second))
        assertFalse(listOf(library, first).isOpenedFromFilteredLibrary(first))
        assertFalse(listOf(first).isOpenedFromFilteredLibrary(first))
    }
}
