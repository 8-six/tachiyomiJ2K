package eu.kanade.tachiyomi.feature.manga.state

import androidx.lifecycle.ViewModelStore
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class EntryReadUndoTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `an undone read mark leaves the place, the download and the trackers alone`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                downloaded()
                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/1"))
                advanceUntilIdle()

                assertEquals(
                    EntryMessage.ChapterMarked(path = "/1", isRead = true),
                    viewModel.state.value.message,
                )
                assertTrue(chapter().isRead)

                viewModel.onWorkEvent(EntryWorkEvent.ReadUndone)
                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                advanceUntilIdle()

                assertFalse(chapter().isRead)
                assertEquals(PLACE, chapter().position.index)
                assertTrue(downloads.runs.isEmpty())
                assertTrue(tracking.markedRead.isEmpty())
            }
        }

    @Test
    fun `an undone unread mark gives the place back`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                downloaded(isRead = true)
                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/1"))
                advanceUntilIdle()

                assertEquals(0L, chapter().position.index)

                viewModel.onWorkEvent(EntryWorkEvent.ReadUndone)
                advanceUntilIdle()

                assertTrue(chapter().isRead)
                assertEquals(PLACE, chapter().position.index)
            }
        }

    @Test
    fun `the download goes and the trackers hear once the message is gone`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                downloaded()
                val viewModel = viewModel()

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/1"))
                advanceUntilIdle()

                assertTrue(downloads.runs.isEmpty())

                viewModel.onWorkEvent(EntryWorkEvent.MessageShown)
                advanceUntilIdle()

                assertEquals(listOf(listOf("/1") to ChapterDownloadAction.DELETE), downloads.runs)
                assertEquals(listOf(listOf("/1")), tracking.markedRead)
            }
        }

    @Test
    fun `closing the page keeps the mark and what follows it`() =
        runTest(main.testDispatcher) {
            withFixture(this) {
                downloaded()
                val viewModel = viewModel()
                val store = ViewModelStore().apply { put("entry", viewModel) }

                viewModel.onChapterEvent(EntryChapterEvent.ReadToggled("/1"))
                advanceUntilIdle()
                store.clear()
                advanceUntilIdle()

                assertTrue(chapter().isRead)
                assertEquals(listOf(listOf("/1") to ChapterDownloadAction.DELETE), downloads.runs)
                assertEquals(listOf(listOf("/1")), tracking.markedRead)
            }
        }

    private fun EntryFixture.downloaded(isRead: Boolean = false) {
        markInitialized()
        insertChapter(StoredChapter(path = "/1", sourceOrder = 0L, position = PLACE, isRead = isRead))
        preferences.removeAfterMarkedAsRead().set(true)
        downloads.states.value = mapOf("/1" to ChapterDownload(ChapterDownloadStatus.DOWNLOADED))
    }

    private suspend fun EntryFixture.chapter(): Chapter = checkNotNull(library.getWork(key)).chapters.single()

    private companion object {
        const val PLACE = 7L
    }
}
