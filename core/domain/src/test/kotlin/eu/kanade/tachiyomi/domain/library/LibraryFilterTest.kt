package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryFilterTest {
    @Test
    fun `unread filters split unstarted, started and fully read entries`() {
        val unstarted = entry(workKey("/unstarted"), "Unstarted", chapters = listOf(chapter("a"), chapter("b")))
        val started =
            entry(workKey("/started"), "Started", chapters = listOf(chapter("a", isRead = true), chapter("b")))
        val finished = entry(workKey("/finished"), "Finished", chapters = listOf(chapter("a", isRead = true)))
        val empty = entry(workKey("/empty"), "Empty")
        val entries = listOf(unstarted, started, finished, empty)

        assertEquals(
            listOf(unstarted, started),
            LibraryFilter(unread = UnreadFilter.INCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(finished, empty),
            LibraryFilter(unread = UnreadFilter.EXCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(unstarted),
            LibraryFilter(unread = UnreadFilter.UNREAD_AND_UNSTARTED).filtered(entries),
        )
        assertEquals(
            listOf(started),
            LibraryFilter(unread = UnreadFilter.UNREAD_AND_STARTED).filtered(entries),
        )
        assertEquals(entries, LibraryFilter(unread = UnreadFilter.IGNORE).filtered(entries))
    }

    @Test
    fun `downloaded filter includes local and downloaded entries`() {
        val local =
            entry(
                key = workKey("/local"),
                title = "Local",
                details = LibraryDetails(source = LibrarySource(name = "Local", isLocal = true)),
            )
        val downloaded =
            entry(
                key = workKey("/downloaded"),
                title = "Downloaded",
                details = LibraryDetails(activity = LibraryActivity(downloadedChapters = 3)),
            )
        val remote = entry(workKey("/remote"), "Remote")
        val entries = listOf(local, downloaded, remote)

        assertEquals(
            listOf(local, downloaded),
            LibraryFilter(downloaded = FilterState.INCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(remote),
            LibraryFilter(downloaded = FilterState.EXCLUDE).filtered(entries),
        )
    }

    @Test
    fun `completed filter checks the publication status`() {
        val completed =
            entry(
                key = workKey("/completed"),
                title = "Completed",
                details = LibraryDetails(publication = LibraryPublication(status = PublicationStatus.COMPLETED)),
            )
        val ongoing =
            entry(
                key = workKey("/ongoing"),
                title = "Ongoing",
                details = LibraryDetails(publication = LibraryPublication(status = PublicationStatus.ONGOING)),
            )
        val entries = listOf(completed, ongoing)

        assertEquals(
            listOf(completed),
            LibraryFilter(completed = FilterState.INCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(ongoing),
            LibraryFilter(completed = FilterState.EXCLUDE).filtered(entries),
        )
    }

    @Test
    fun `tracked filter can narrow to one tracker`() {
        val both =
            entry(
                key = workKey("/both"),
                title = "Both",
                details =
                    LibraryDetails(
                        activity = LibraryActivity(tracking = LibraryTracking(trackedBy = setOf(1, 2))),
                    ),
            )
        val second =
            entry(
                key = workKey("/second"),
                title = "Second",
                details = LibraryDetails(activity = LibraryActivity(tracking = LibraryTracking(trackedBy = setOf(2)))),
            )
        val none = entry(workKey("/none"), "None")
        val entries = listOf(both, second, none)

        assertEquals(
            listOf(both, second),
            LibraryFilter(tracked = FilterState.INCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(none),
            LibraryFilter(tracked = FilterState.EXCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(both),
            LibraryFilter(tracked = FilterState.INCLUDE, trackerId = 1).filtered(entries),
        )
        assertEquals(
            listOf(second, none),
            LibraryFilter(tracked = FilterState.EXCLUDE, trackerId = 1).filtered(entries),
        )
        assertEquals(entries, LibraryFilter(trackerId = 1).filtered(entries))
    }

    @Test
    fun `bookmarked filter checks bookmarked chapters`() {
        val marked =
            entry(
                key = workKey("/marked"),
                title = "Marked",
                chapters = listOf(chapter("a", isBookmarked = true)),
            )
        val plain = entry(workKey("/plain"), "Plain", chapters = listOf(chapter("a")))
        val entries = listOf(marked, plain)

        assertEquals(
            listOf(marked),
            LibraryFilter(bookmarked = FilterState.INCLUDE).filtered(entries),
        )
        assertEquals(
            listOf(plain),
            LibraryFilter(bookmarked = FilterState.EXCLUDE).filtered(entries),
        )
    }

    @Test
    fun `media kind filter works as a content type filter`() {
        val manga = entry(workKey("/manga"), "Manga", kind = MediaKind.MANGA)
        val novel = entry(workKey("/novel"), "Novel", kind = MediaKind.NOVEL)
        val entries = listOf(manga, novel)

        assertEquals(listOf(manga), LibraryFilter(mediaKind = MediaKind.MANGA).filtered(entries))
        assertEquals(listOf(novel), LibraryFilter(mediaKind = MediaKind.NOVEL).filtered(entries))
        assertEquals(entries, LibraryFilter(mediaKind = null).filtered(entries))
    }

    @Test
    fun `series type filter treats manhwa as webtoon`() {
        val manhwa =
            entry(
                key = workKey("/manhwa"),
                title = "Manhwa",
                details = LibraryDetails(publication = LibraryPublication(seriesType = SeriesType.MANHWA)),
            )
        val webtoon =
            entry(
                key = workKey("/webtoon"),
                title = "Webtoon",
                details = LibraryDetails(publication = LibraryPublication(seriesType = SeriesType.WEBTOON)),
            )
        val manga =
            entry(
                key = workKey("/manga"),
                title = "Manga",
                details = LibraryDetails(publication = LibraryPublication(seriesType = SeriesType.MANGA)),
            )
        val unknown = entry(workKey("/unknown"), "Unknown")
        val entries = listOf(manhwa, webtoon, manga, unknown)

        assertEquals(
            listOf(manhwa, webtoon),
            LibraryFilter(seriesType = SeriesType.MANHWA).filtered(entries),
        )
        assertEquals(
            listOf(manga),
            LibraryFilter(seriesType = SeriesType.MANGA).filtered(entries),
        )
        assertEquals(entries, LibraryFilter(seriesType = null).filtered(entries))
    }

    @Test
    fun `combined filters require every condition`() {
        val matching =
            entry(
                key = workKey("/matching"),
                title = "Matching",
                details =
                    LibraryDetails(
                        publication = LibraryPublication(status = PublicationStatus.COMPLETED),
                        activity = LibraryActivity(downloadedChapters = 2),
                    ),
                chapters = listOf(chapter("a", isBookmarked = true, isRead = false)),
            )
        val wrongStatus =
            entry(
                key = workKey("/status"),
                title = "Status",
                details =
                    LibraryDetails(
                        publication = LibraryPublication(status = PublicationStatus.ONGOING),
                        activity = LibraryActivity(downloadedChapters = 2),
                    ),
                chapters = listOf(chapter("a", isBookmarked = true, isRead = false)),
            )
        val entries = listOf(matching, wrongStatus)

        val filter =
            LibraryFilter(
                unread = UnreadFilter.INCLUDE,
                downloaded = FilterState.INCLUDE,
                completed = FilterState.INCLUDE,
                bookmarked = FilterState.INCLUDE,
            )

        assertEquals(listOf(matching), filter.filtered(entries))
    }

    @Test
    fun `empty entry list stays empty`() {
        assertTrue(LibraryFilter(unread = UnreadFilter.INCLUDE).filtered(emptyList()).isEmpty())
    }

    @Test
    fun `isActive reflects any meaningful filter`() {
        assertFalse(LibraryFilter().isActive)
        assertFalse(LibraryFilter(trackerId = 4).isActive)
        assertTrue(LibraryFilter(mediaKind = MediaKind.NOVEL).isActive)
        assertTrue(LibraryFilter(unread = UnreadFilter.INCLUDE).isActive)
        assertTrue(LibraryFilter(downloaded = FilterState.EXCLUDE).isActive)
        assertTrue(LibraryFilter(completed = FilterState.INCLUDE).isActive)
        assertTrue(LibraryFilter(tracked = FilterState.INCLUDE).isActive)
        assertTrue(LibraryFilter(bookmarked = FilterState.EXCLUDE).isActive)
        assertTrue(LibraryFilter(seriesType = SeriesType.COMIC).isActive)
        assertTrue(LibraryFilter(tracked = FilterState.INCLUDE, trackerId = 4).isActive)
    }
}
