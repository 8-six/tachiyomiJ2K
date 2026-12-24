package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NewChapterDownloadsTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")
    private val chapters =
        listOf(
            chapter(path = "/c3", order = 0),
            chapter(path = "/c2", order = 1),
            chapter(path = "/c1", order = 2, isRead = true),
            chapter(path = "/c0", order = 3, isBlacklisted = true),
        )
    private val update =
        LibraryUpdateNewChapters(
            work = LibraryUpdateWork(key = key, title = "Work"),
            chapterPaths = listOf("/c3", "/c2", "/c1", "/c0"),
            chapterTitles = listOf("3", "2", "1", "0"),
        )

    @Test
    fun `queues the unread new chapters oldest first`() {
        val targets = targets(entries = listOf(entry()))

        assertEquals(listOf("/c2", "/c3"), targets.map { target -> target.chapter.path })
    }

    @Test
    fun `a work without a category counts as the default one`() {
        assertEquals(2, targets(entries = listOf(entry()), included = setOf(0L)).size)
        assertTrue(targets(entries = listOf(entry()), excluded = setOf(0L)).isEmpty())
    }

    @Test
    fun `only included categories download when some are included`() {
        assertEquals(2, targets(entries = listOf(entry(categoryId = 5L)), included = setOf(5L)).size)
        assertTrue(targets(entries = listOf(entry(categoryId = 6L)), included = setOf(5L)).isEmpty())
    }

    @Test
    fun `an excluded category wins over an included one`() {
        val entries = listOf(entry(categoryId = 5L), entry(categoryId = 6L))

        assertTrue(targets(entries = entries, included = setOf(5L), excluded = setOf(6L)).isEmpty())
    }

    @Test
    fun `works outside the library or without downloads queue nothing`() {
        assertTrue(targets(entries = listOf(entry(isFavorite = false))).isEmpty())
        assertTrue(targets(entries = emptyList()).isEmpty())
        assertTrue(targets(entries = listOf(entry()), isDownloadable = false).isEmpty())
    }

    private fun targets(
        entries: List<LibraryEntry>,
        included: Set<Long> = emptySet(),
        excluded: Set<Long> = emptySet(),
        isDownloadable: Boolean = true,
    ) = runBlocking {
        newChapterTargets(
            updates = listOf(update),
            entries = entries,
            categories = NewChapterCategories(includedIds = included, excludedIds = excluded),
            downloadWork = { entry ->
                DownloadWork(
                    source = DownloadSource(id = 1L, name = "Source"),
                    path = entry.key.path,
                    title = entry.title,
                ).takeIf { isDownloadable }
            },
            chaptersOf = { chapters },
        )
    }

    private fun entry(
        categoryId: Long? = null,
        isFavorite: Boolean = true,
    ) = LibraryEntry(
        work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = isFavorite),
        chapters = chapters,
        details = LibraryDetails(category = categoryId?.let { id -> LibraryCategory(id = id, name = "Category $id") }),
    )

    private fun chapter(
        path: String,
        order: Long,
        isRead: Boolean = false,
        isBlacklisted: Boolean = false,
    ) = Chapter(
        path = path,
        title = path,
        sourceOrder = order,
        position = ReadingPosition.Page(0),
        isRead = isRead,
        isBookmarked = false,
        isBlacklisted = isBlacklisted,
    )
}
