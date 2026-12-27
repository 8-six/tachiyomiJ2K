package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelMassActionTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    // Listed newest first: /5, /4, /3, /2, /1; reading order is /1 to /5.
    private val stored =
        (1..5).map { number ->
            StoredChapter(path = "/$number", sourceOrder = 5L - number, number = number.toDouble())
        }

    @Test
    fun `download next takes the first unread chapters not downloaded yet in reading order`() =
        withEntry { viewModel ->
            downloads.states.value = mapOf("/2" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED))
            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/1"))
            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()
            downloads.runs.clear()

            viewModel.onMassAction(EntryMassAction.DOWNLOAD_NEXT)
            settle()
            viewModel.onMassAction(EntryMassAction.DOWNLOAD_NEXT_5)
            settle()
            viewModel.onMassAction(EntryMassAction.DOWNLOAD_ALL)
            settle()

            assertEquals(
                listOf(
                    listOf("/3") to ChapterDownloadAction.DOWNLOAD,
                    listOf("/3", "/4", "/5") to ChapterDownloadAction.DOWNLOAD,
                    listOf("/1", "/3", "/4", "/5") to ChapterDownloadAction.DOWNLOAD,
                ),
                downloads.runs.map { (paths, action) -> paths.sorted() to action },
            )
        }

    @Test
    fun `remove read and remove all but bookmarked take only downloaded chapters`() =
        withEntry { viewModel ->
            downloads.states.value =
                listOf("/1", "/2", "/3").associateWith { ChapterDownload(ChapterDownloadStatus.DOWNLOADED) }

            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/1"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/4"))
            viewModel.onBulkAction(EntryBulkAction.MARK_READ)
            settle()
            viewModel.onEvent(EntrySelectionEvent.LongPressed("/2"))
            viewModel.onBulkAction(EntryBulkAction.BOOKMARK)
            settle()
            downloads.runs.clear()

            viewModel.onMassAction(EntryMassAction.REMOVE_READ)
            settle()
            viewModel.onMassAction(EntryMassAction.REMOVE_NON_BOOKMARKED)
            settle()

            assertEquals(
                listOf(
                    listOf("/1") to ChapterDownloadAction.DELETE,
                    listOf("/1", "/3") to ChapterDownloadAction.DELETE,
                ),
                downloads.runs.map { (paths, action) -> paths.sorted() to action },
            )
        }

    @Test
    fun `mark all read and unread act on every shown chapter`() =
        withEntry { viewModel ->
            viewModel.onMassAction(EntryMassAction.MARK_ALL_READ)
            settle()

            assertEquals(stored.map { it.path }.toSet(), readPaths())

            viewModel.onMassAction(EntryMassAction.MARK_ALL_UNREAD)
            settle()

            assertEquals(emptySet<String>(), readPaths())
        }

    @Test
    fun `a custom range picks the first and last chapter, then runs its action and ends`() =
        withEntry { viewModel ->
            downloads.states.value =
                stored.associate { chapter -> chapter.path to ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED) }

            settle()
            viewModel.onEvent(EntrySelectionEvent.RangeStarted(EntryBulkAction.DOWNLOAD))

            assertEquals(EntrySelection(rangeAction = EntryBulkAction.DOWNLOAD), viewModel.state.value.selection)

            viewModel.onEvent(EntrySelectionEvent.Toggled("/4"))
            viewModel.onEvent(EntrySelectionEvent.Toggled("/2"))
            settle()

            assertEquals(
                listOf(listOf("/2", "/3", "/4") to ChapterDownloadAction.DOWNLOAD),
                downloads.runs.map { (paths, action) -> paths.sorted() to action },
            )
            assertFalse(viewModel.state.value.selection.isActive)
        }

    private fun withEntry(block: suspend EntryFixture.(EntryViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            withFixture(this) {
                stored.forEach(::insertChapter)
                markInitialized()
                block(viewModel())
            }
        }

    private fun EntryFixture.settle() = dispatcher.scheduler.advanceUntilIdle()

    private suspend fun EntryFixture.readPaths(): Set<String> =
        chapters.getChapters(key).filter(ChapterRecord::isRead).mapTo(mutableSetOf()) { it.path }
}
