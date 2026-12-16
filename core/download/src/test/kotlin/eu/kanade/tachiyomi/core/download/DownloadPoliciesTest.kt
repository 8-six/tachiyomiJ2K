package eu.kanade.tachiyomi.core.download

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DownloadPoliciesTest {
    @Test
    fun `new chapters require a favorite work and enabled download`() {
        assertFalse(
            shouldDownloadNewChapters(
                isFavorite = false,
                downloadNewChapters = true,
                includedCategoryIds = emptySet(),
                excludedCategoryIds = emptySet(),
                workCategoryIds = emptySet(),
            ),
        )
        assertFalse(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = false,
                includedCategoryIds = emptySet(),
                excludedCategoryIds = emptySet(),
                workCategoryIds = emptySet(),
            ),
        )
        assertTrue(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = emptySet(),
                excludedCategoryIds = emptySet(),
                workCategoryIds = emptySet(),
            ),
        )
    }

    @Test
    fun `new chapter categories apply excluded then included filtering`() {
        assertFalse(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = setOf(1L),
                excludedCategoryIds = setOf(2L),
                workCategoryIds = setOf(1L, 2L),
            ),
        )
        assertFalse(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = setOf(2L),
                excludedCategoryIds = emptySet(),
                workCategoryIds = setOf(1L),
            ),
        )
        assertTrue(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = setOf(1L),
                excludedCategoryIds = emptySet(),
                workCategoryIds = setOf(1L),
            ),
        )
        assertFalse(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = emptySet(),
                excludedCategoryIds = setOf(0L),
                workCategoryIds = emptySet(),
            ),
        )
        assertTrue(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = setOf(0L),
                excludedCategoryIds = emptySet(),
                workCategoryIds = emptySet(),
            ),
        )
        assertTrue(
            shouldDownloadNewChapters(
                isFavorite = true,
                downloadNewChapters = true,
                includedCategoryIds = emptySet(),
                excludedCategoryIds = setOf(5L),
                workCategoryIds = setOf(1L),
            ),
        )
    }

    @Test
    fun `auto download while reading needs favorite and downloaded current and next chapters`() {
        val upcoming = listOf("next", "after", "later")

        assertTrue(
            chaptersToDownloadWhileReading(
                isFavorite = false,
                chaptersAhead = 3,
                isCurrentChapterDownloaded = true,
                isNextChapterDownloaded = true,
                upcomingUnreadChapters = upcoming,
            ).isEmpty(),
        )
        assertTrue(
            chaptersToDownloadWhileReading(
                isFavorite = true,
                chaptersAhead = 0,
                isCurrentChapterDownloaded = true,
                isNextChapterDownloaded = true,
                upcomingUnreadChapters = upcoming,
            ).isEmpty(),
        )
        assertTrue(
            chaptersToDownloadWhileReading(
                isFavorite = true,
                chaptersAhead = 3,
                isCurrentChapterDownloaded = false,
                isNextChapterDownloaded = true,
                upcomingUnreadChapters = upcoming,
            ).isEmpty(),
        )
        assertTrue(
            chaptersToDownloadWhileReading(
                isFavorite = true,
                chaptersAhead = 3,
                isCurrentChapterDownloaded = true,
                isNextChapterDownloaded = false,
                upcomingUnreadChapters = upcoming,
            ).isEmpty(),
        )
        assertEquals(
            listOf("next"),
            chaptersToDownloadWhileReading(
                isFavorite = true,
                chaptersAhead = 2,
                isCurrentChapterDownloaded = true,
                isNextChapterDownloaded = true,
                upcomingUnreadChapters = upcoming,
            ),
        )
        assertEquals(
            listOf("next", "after"),
            chaptersToDownloadWhileReading(
                isFavorite = true,
                chaptersAhead = 3,
                isCurrentChapterDownloaded = true,
                isNextChapterDownloaded = true,
                upcomingUnreadChapters = upcoming,
            ),
        )
    }

    @Test
    fun `remove after read picks the chapter at the configured slot`() {
        val readingOrder = listOf("one", "two", "three", "four", "five")

        assertNull(chapterToRemoveAfterRead(readingOrder = readingOrder, currentIndex = 4, slots = -1))
        assertEquals("five", chapterToRemoveAfterRead(readingOrder = readingOrder, currentIndex = 4, slots = 0))
        assertEquals("four", chapterToRemoveAfterRead(readingOrder = readingOrder, currentIndex = 4, slots = 1))
        assertEquals("one", chapterToRemoveAfterRead(readingOrder = readingOrder, currentIndex = 4, slots = 4))
        assertNull(chapterToRemoveAfterRead(readingOrder = readingOrder, currentIndex = 0, slots = 1))
    }

    @Test
    @Suppress("LongMethod") // Matrix covers every J2K removal guard and bookmark combination.
    fun `remove after reading respects excluded categories and bookmarks`() {
        assertFalse(
            shouldRemoveAfterReading(
                removeAfterReadSlots = -1,
                hasTarget = true,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = emptySet(),
                isBookmarked = false,
                removeBookmarkedChapters = true,
            ),
        )
        assertFalse(
            shouldRemoveAfterReading(
                removeAfterReadSlots = 0,
                hasTarget = false,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = emptySet(),
                isBookmarked = false,
                removeBookmarkedChapters = true,
            ),
        )
        assertFalse(
            shouldRemoveAfterReading(
                removeAfterReadSlots = 0,
                hasTarget = true,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = setOf(1L),
                isBookmarked = false,
                removeBookmarkedChapters = true,
            ),
        )
        assertFalse(
            shouldRemoveAfterReading(
                removeAfterReadSlots = 0,
                hasTarget = true,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = emptySet(),
                isBookmarked = true,
                removeBookmarkedChapters = false,
            ),
        )
        assertTrue(
            shouldRemoveAfterReading(
                removeAfterReadSlots = 0,
                hasTarget = true,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = setOf(2L),
                isBookmarked = false,
                removeBookmarkedChapters = false,
            ),
        )
        assertTrue(
            shouldRemoveAfterReading(
                removeAfterReadSlots = 0,
                hasTarget = true,
                workCategoryIds = setOf(1L),
                excludedCategoryIds = emptySet(),
                isBookmarked = true,
                removeBookmarkedChapters = true,
            ),
        )
    }

    @Test
    fun `remove after marked read respects mark state preference and bookmarks`() {
        assertTrue(
            shouldRemoveAfterMarkedAsRead(
                isMarkedRead = true,
                removeAfterMarkedAsRead = true,
                isBookmarked = false,
                removeBookmarkedChapters = false,
            ),
        )
        assertFalse(
            shouldRemoveAfterMarkedAsRead(
                isMarkedRead = false,
                removeAfterMarkedAsRead = true,
                isBookmarked = false,
                removeBookmarkedChapters = true,
            ),
        )
        assertFalse(
            shouldRemoveAfterMarkedAsRead(
                isMarkedRead = true,
                removeAfterMarkedAsRead = false,
                isBookmarked = false,
                removeBookmarkedChapters = true,
            ),
        )
        assertFalse(
            shouldRemoveAfterMarkedAsRead(
                isMarkedRead = true,
                removeAfterMarkedAsRead = true,
                isBookmarked = true,
                removeBookmarkedChapters = false,
            ),
        )
        assertTrue(
            shouldRemoveAfterMarkedAsRead(
                isMarkedRead = true,
                removeAfterMarkedAsRead = true,
                isBookmarked = true,
                removeBookmarkedChapters = true,
            ),
        )
    }

    @Test
    fun `cleanup policies remove non favorites and read chapters only when enabled`() {
        assertFalse(shouldRemoveWorkOnCleanup(isFavorite = true, removeNonFavorites = true))
        assertTrue(shouldRemoveWorkOnCleanup(isFavorite = false, removeNonFavorites = true))
        assertFalse(shouldRemoveWorkOnCleanup(isFavorite = false, removeNonFavorites = false))
        assertTrue(shouldRemoveChapterOnCleanup(isRead = true, removeRead = true))
        assertFalse(shouldRemoveChapterOnCleanup(isRead = false, removeRead = true))
        assertFalse(shouldRemoveChapterOnCleanup(isRead = true, removeRead = false))
    }
}
