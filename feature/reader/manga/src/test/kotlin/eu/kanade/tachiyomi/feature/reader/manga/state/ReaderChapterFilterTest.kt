package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReaderChapterFilterTest {
    private val unread = chapter(path = "/1", order = 2L)
    private val read = chapter(path = "/2", order = 1L, isRead = true)
    private val current = chapter(path = "/3", order = 0L, isRead = true)

    @Test
    fun `an unread filter hides the read chapters`() =
        runTest {
            val shown =
                chaptersShownInList(
                    chapters = listOf(unread, read, current),
                    metadata = WorkMetadata(),
                    defaults = ChapterListSettings(unread = ChapterTriState.INCLUDE),
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                )

            assertEquals(setOf("/1"), shown.paths())
        }

    @Test
    fun `a download filter keeps only the saved chapters`() =
        runTest {
            val shown =
                chaptersShownInList(
                    chapters = listOf(unread, read, current),
                    metadata = WorkMetadata(),
                    defaults = ChapterListSettings(downloaded = ChapterTriState.INCLUDE),
                    isSmartMergeGlobal = false,
                    isDownloaded = { chapter -> chapter.path == "/2" },
                )

            assertEquals(setOf("/2"), shown.paths())
        }

    @Test
    fun `no filter keeps every chapter, with or without a metadata row`() =
        runTest {
            val all = listOf(unread, read, current)

            assertEquals(
                all.paths(),
                chaptersShownInList(
                    chapters = all,
                    metadata = WorkMetadata(),
                    defaults = ChapterListSettings(),
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                ).paths(),
            )
            assertEquals(
                all.paths(),
                chaptersShownInList(
                    chapters = all,
                    metadata = null,
                    defaults = ChapterListSettings(),
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                ).paths(),
            )
        }

    @Test
    fun `a global filter still applies when the work has no metadata row`() =
        runTest {
            val shown =
                chaptersShownInList(
                    chapters = listOf(unread, read, current),
                    metadata = null,
                    defaults = ChapterListSettings(unread = ChapterTriState.INCLUDE),
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                )

            assertEquals(setOf("/1"), shown.paths())
        }

    @Test
    fun `without skip filtered the list filters are ignored but a hidden group stays out`() =
        runTest {
            val hidden = chapter(path = "/4", order = 3L).copy(scanlator = "Bad group")

            val shown =
                chaptersShownInList(
                    chapters = listOf(hidden, unread, read, current),
                    metadata = WorkMetadata(filteredScanlators = "Bad group"),
                    defaults = ChapterListSettings(unread = ChapterTriState.INCLUDE),
                    isSmartMergeGlobal = false,
                    isDownloaded = { false },
                    isFilterSkipped = false,
                )

            assertEquals(setOf("/1", "/2", "/3"), shown.paths())
        }

    private fun List<Chapter>.paths(): Set<String> = mapTo(mutableSetOf()) { chapter -> chapter.path }

    private fun chapter(
        path: String,
        order: Long,
        isRead: Boolean = false,
    ): Chapter =
        Chapter(
            path = path,
            title = path,
            sourceOrder = order,
            position = ReadingPosition.Page(0),
            isRead = isRead,
            isBookmarked = false,
        )
}
