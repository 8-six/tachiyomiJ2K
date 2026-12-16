package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class StoredLibraryPreferencesTest {
    @Test
    fun `missing storage returns defaults`() {
        val preferences = StoredLibraryPreferences(FakeKeyValueStorage())

        assertEquals(LibraryFilter(), preferences.filter)
        assertEquals(LibrarySorting(), preferences.sorting)
        assertEquals(LibraryGrouping.CATEGORY, preferences.grouping)
        assertEquals(LibraryBadgeSettings(), preferences.badgeSettings)
    }

    @Test
    fun `updates round trip every field through the storage`() {
        val storage = FakeKeyValueStorage()
        val preferences = StoredLibraryPreferences(storage)
        val filter =
            LibraryFilter(
                mediaKind = MediaKind.NOVEL,
                unread = UnreadFilter.UNREAD_AND_STARTED,
                downloaded = FilterState.EXCLUDE,
                completed = FilterState.INCLUDE,
                tracked = FilterState.EXCLUDE,
                bookmarked = FilterState.INCLUDE,
                seriesType = SeriesType.MANHWA,
                trackerId = 12L,
                tags = listOf("Action", "Sci-Fi"),
                sourceId = 5L,
                languageTag = "pt-BR",
            )
        val sorting =
            LibrarySorting(
                sort = LibrarySort.DATE_FETCHED,
                isAscending = false,
                isTitleArticlesRemoved = true,
            )
        val badges =
            LibraryBadgeSettings(
                unreadMode = UnreadBadgeMode.DOT,
                isDownloadBadgeShown = true,
                isLanguageBadgeShown = true,
            )

        preferences.updateFilter(filter)
        preferences.updateSorting(sorting)
        preferences.updateGrouping(LibraryGrouping.TRACKING_STATUS)
        preferences.updateBadgeSettings(badges)
        val reloaded = StoredLibraryPreferences(storage)

        assertEquals(filter, reloaded.filter)
        assertEquals(sorting, reloaded.sorting)
        assertEquals(LibraryGrouping.TRACKING_STATUS, reloaded.grouping)
        assertEquals(badges, reloaded.badgeSettings)
    }

    @Test
    fun `updates persist in a file across preference instances`(
        @TempDir directory: Path,
    ) {
        val file = directory.resolve("library.kv")
        val first = StoredLibraryPreferences(FileKeyValueStorage(file))
        val filter =
            LibraryFilter(
                mediaKind = MediaKind.MANGA,
                unread = UnreadFilter.INCLUDE,
                seriesType = SeriesType.WEBTOON,
            )

        first.updateFilter(filter)
        first.updateSorting(LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false))
        first.updateGrouping(LibraryGrouping.SOURCE)
        first.updateBadgeSettings(LibraryBadgeSettings(unreadMode = UnreadBadgeMode.NONE))
        val second = StoredLibraryPreferences(FileKeyValueStorage(file))

        assertEquals(filter, second.filter)
        assertEquals(
            LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false),
            second.sorting,
        )
        assertEquals(LibraryGrouping.SOURCE, second.grouping)
        assertEquals(LibraryBadgeSettings(unreadMode = UnreadBadgeMode.NONE), second.badgeSettings)
    }

    @Test
    fun `filter values escape separators and backslashes`() {
        val storage = FakeKeyValueStorage()
        val preferences = StoredLibraryPreferences(storage)
        val filter =
            LibraryFilter(
                tags = listOf("a;b", "c=d", "e\\f", "g\\;=h"),
                languageTag = "x;y=z\\w",
                sourceId = 7L,
                trackerId = 12L,
            )

        preferences.updateFilter(filter)
        val reloaded = StoredLibraryPreferences(storage).filter

        assertEquals(filter, reloaded)
        assertEquals(
            listOf("a;b", "c=d", "e\\f", "g\\;=h"),
            reloaded.tags,
        )
    }

    @Test
    fun `reads legacy unescaped values including semicolons and equals in tags`() {
        val storage = FakeKeyValueStorage()

        storage.putString(
            key = "library_filter",
            value = "unread=INCLUDE;tags=A=B\u001FC=D;sourceId=7;languageTag=pt-BR;trackerId=9",
        )
        val filter = StoredLibraryPreferences(storage).filter

        assertEquals(UnreadFilter.INCLUDE, filter.unread)
        assertEquals(listOf("A=B", "C=D"), filter.tags)
        assertEquals(7L, filter.sourceId)
        assertEquals("pt-BR", filter.languageTag)
        assertEquals(9L, filter.trackerId)
    }

    @Test
    fun `corrupt values fall back to defaults`() {
        val storage = FakeKeyValueStorage()

        storage.putString(key = "library_filter", value = "unread=NOPE;trackerId=bad;garbage")
        storage.putString(key = "library_sorting", value = "sort=UNKNOWN;ascending=maybe")
        storage.putString(key = "library_grouping", value = "UNKNOWN")
        storage.putString(key = "library_badges", value = "unreadMode=UNKNOWN;download=nope")

        val preferences = StoredLibraryPreferences(storage)

        assertEquals(LibraryFilter(), preferences.filter)
        assertEquals(LibrarySorting(), preferences.sorting)
        assertEquals(LibraryGrouping.CATEGORY, preferences.grouping)
        assertEquals(LibraryBadgeSettings(), preferences.badgeSettings)
    }
}
