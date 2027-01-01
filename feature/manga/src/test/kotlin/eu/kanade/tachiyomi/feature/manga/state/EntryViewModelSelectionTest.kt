package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelSelectionTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    // Listed newest first: /5, /4, /3, /2, /1.
    private val stored =
        (1..5).map { number ->
            StoredChapter(path = "/$number", sourceOrder = 5L - number, number = number.toDouble())
        }

    @Test
    fun `a long press starts the selection and taps add and remove chapters`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/4"))

            assertEquals(EntrySelection(paths = setOf("/4"), anchor = "/4"), viewModel.state.value.selection)

            viewModel.onEvent(EntrySelectionEvent.Toggled("/2"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/4"))

            assertEquals(EntrySelection(paths = setOf("/2"), anchor = "/2"), viewModel.state.value.selection)

            viewModel.onEvent(EntrySelectionEvent.Toggled("/2"))

            assertFalse(viewModel.state.value.selection.isActive)
        }

    @Test
    fun `a long press on a second chapter selects the range between them, either way`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/4"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))

            assertEquals(setOf("/4", "/3", "/2"), viewModel.state.value.selection.paths)

            viewModel.onEvent(EntrySelectionEvent.Cleared)
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/1"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/5"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))

            assertEquals(setOf("/5", "/4", "/3", "/1"), viewModel.state.value.selection.paths)
        }

    @Test
    fun `select all, invert and clear`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/5"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/1"))
            viewModel.onEvent(EntrySelectionEvent.Inverted)

            assertEquals(setOf("/4", "/3", "/2"), viewModel.state.value.selection.paths)

            viewModel.onEvent(EntrySelectionEvent.AllSelected)

            assertEquals(stored.map { it.path }.toSet(), viewModel.state.value.selection.paths)

            viewModel.onEvent(EntrySelectionEvent.Inverted)

            assertFalse(viewModel.state.value.selection.isActive)

            viewModel.onEvent(EntrySelectionEvent.AllSelected)
            viewModel.onEvent(EntrySelectionEvent.Cleared)

            assertEquals(EntrySelection(), viewModel.state.value.selection)
        }

    @Test
    fun `a filter drops the picks it hides`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/5"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()
            viewModel.onEvent(EntrySelectionEvent.AllSelected)
            viewModel.onListEvent(
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.UNREAD, state = ChapterTriState.INCLUDE),
            )
            settle()

            assertEquals(setOf("/2", "/1"), viewModel.state.value.selection.paths)
        }

    @Test
    fun `read marks apply to every pick and end the selection`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/4"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))

            assertTrue(EntryBulkAction.MARK_READ in viewModel.state.value.bulkActions)
            assertFalse(EntryBulkAction.MARK_UNREAD in viewModel.state.value.bulkActions)

            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()

            assertEquals(setOf("/4", "/3", "/2"), readPaths())
            assertFalse(viewModel.state.value.selection.isActive)

            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/1"))
            viewModel.onBulkAction(EntryBulkAction.MARK_UNREAD)
            settle()

            assertEquals(setOf("/4", "/2"), readPaths())
        }

    @Test
    fun `picks read only in part leave the way back to the menu`() =
        selecting { viewModel ->
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))

            assertTrue(EntryBulkAction.MARK_UNREAD in viewModel.state.value.bulkActions)
            assertEquals(listOf(EntryBulkAction.HIDE), viewModel.state.value.extraBulkActions)
            assertEquals(
                "/3",
                viewModel.state.value.pickedChapter
                    ?.path,
            )

            viewModel.onEvent(EntrySelectionEvent.Toggled("/2"))

            assertTrue(EntryBulkAction.MARK_READ in viewModel.state.value.bulkActions)
            assertEquals(
                listOf(EntryBulkAction.MARK_UNREAD, EntryBulkAction.HIDE),
                viewModel.state.value.extraBulkActions,
            )
            assertEquals(null, viewModel.state.value.pickedChapter)
        }

    @Test
    fun `bookmarks are added and removed for every pick, keeping their color`() =
        selecting { viewModel ->
            chapters.setChapterBookmark(key = key, chapterPath = "/2", isBookmarked = true, bookmarkColor = RED)
            viewModel.onEvent(EntryEvent.Resumed)
            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/1"))

            assertTrue(EntryBulkAction.BOOKMARK in viewModel.state.value.bulkActions)
            assertEquals(
                listOf(EntryBulkAction.REMOVE_BOOKMARK, EntryBulkAction.HIDE),
                viewModel.state.value.extraBulkActions,
            )

            viewModel.onBulkAction(EntryBulkAction.BOOKMARK)
            settle()

            assertEquals(setOf("/3", "/2", "/1"), bookmarkedPaths())
            assertEquals(RED, checkNotNull(chapters.getChapter(key = key, chapterPath = "/2")).bookmarkColor)

            viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/1"))
            viewModel.onBulkAction(EntryBulkAction.REMOVE_BOOKMARK)
            settle()

            assertEquals(setOf("/3"), bookmarkedPaths())
            assertEquals(RED, checkNotNull(chapters.getChapter(key = key, chapterPath = "/2")).bookmarkColor)
        }

    @Test
    fun `download queues the picks not downloaded and delete removes the downloaded ones`() =
        selecting { viewModel ->
            downloads.states.value =
                mapOf(
                    "/5" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED),
                    "/4" to ChapterDownload(ChapterDownloadStatus.QUEUED),
                    "/3" to ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED),
                    "/2" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED),
                    "/1" to ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED),
                )
            settle()
            viewModel.onEvent(EntrySelectionEvent.AllSelected)

            assertEquals(2, viewModel.state.value.downloadedPickCount)

            viewModel.onBulkAction(EntryBulkAction.DOWNLOAD)
            settle()
            viewModel.onEvent(EntrySelectionEvent.AllSelected)
            viewModel.onBulkAction(EntryBulkAction.DELETE_DOWNLOAD)
            settle()

            assertEquals(
                listOf(
                    listOf("/3", "/1") to ChapterDownloadAction.DOWNLOAD,
                    listOf("/5", "/2") to ChapterDownloadAction.DELETE,
                ),
                downloads.runs.map { (paths, action) -> paths.sortedDescending() to action },
            )
        }

    @Test
    fun `marking picks read deletes their downloads when that setting is on`() =
        selecting { viewModel ->
            preferences.removeAfterMarkedAsRead().set(true)
            downloads.states.value = mapOf("/2" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED))
            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/3"))
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))
            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()

            assertEquals(listOf(listOf("/2") to ChapterDownloadAction.DELETE), downloads.runs)
        }

    private fun selecting(block: suspend EntryFixture.(EntryViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            withFixture(this) {
                stored.forEach(::insertChapter)
                markInitialized()
                val viewModel = viewModel()

                assertEquals(
                    stored.reversed().map { it.path },
                    viewModel.state.value.chapters
                        .map { it.path },
                )
                block(viewModel)
            }
        }

    private fun EntryFixture.settle() = dispatcher.scheduler.advanceUntilIdle()

    private suspend fun EntryFixture.readPaths(): Set<String> =
        chapters.getChapters(key).filter(ChapterRecord::isRead).mapTo(mutableSetOf()) { it.path }

    private suspend fun EntryFixture.bookmarkedPaths(): Set<String> =
        chapters.getChapters(key).filter(ChapterRecord::isBookmarked).mapTo(mutableSetOf()) { it.path }

    private companion object {
        const val RED = 0xFFE53935.toInt()
    }
}
