package eu.kanade.tachiyomi.feature.downloads.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val downloading =
        item(
            chapter = "1",
            status = DownloadItemStatus.DOWNLOADING,
            sourceOrder = 3,
            dateUpload = 300,
            chapterNumber = 3.0,
        )
    private val queued = item(chapter = "2", sourceOrder = 2, dateUpload = 100, chapterNumber = 1.0)
    private val narutoQueued = naruto(chapter = "10", sourceOrder = 9, dateUpload = 200, chapterNumber = 10.0)
    private val narutoFailed =
        naruto(
            chapter = "11",
            status = DownloadItemStatus.ERROR,
            sourceOrder = 8,
            dateUpload = 400,
            chapterNumber = 11.0,
        )
    private val completed =
        item(
            chapter = "3",
            status = DownloadItemStatus.DOWNLOADED,
            sourceOrder = 1,
            dateUpload = 150,
            chapterNumber = 4.0,
        )
    private val narutoGroup = narutoQueued.key.group
    private val queue =
        FakeDownloadsQueue(
            DownloadsSnapshot(items = listOf(downloading, queued, narutoQueued, narutoFailed, completed)),
        )
    private val store = FakePreferenceStore()
    private val preferences = Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `the queue snapshot fills the sections`() =
        withViewModel { viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(
                listOf(
                    DownloadSectionKind.DOWNLOADING,
                    DownloadSectionKind.QUEUED,
                    DownloadSectionKind.ERROR,
                    DownloadSectionKind.COMPLETED,
                ),
                state.sections.map { section -> section.kind },
            )
        }

    @Test
    fun `pause and resume follow the queue state`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.PauseToggled)
            advanceUntilIdle()
            queue.snapshot.value = queue.snapshot.value.copy(isPaused = true)
            advanceUntilIdle()
            viewModel.onEvent(DownloadsEvent.PauseToggled)
            advanceUntilIdle()

            assertEquals(listOf("pause", "resume"), queue.calls)
        }

    @Test
    fun `chapter actions reach the queue`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.Cancel(queued.key))
            advanceUntilIdle()
            assertEquals(listOf(queued.key), queue.canceled)

            viewModel.onEvent(DownloadsEvent.Retry(narutoFailed.key))
            advanceUntilIdle()
            assertEquals(listOf(narutoFailed.key), queue.retried)

            queue.retried = null
            viewModel.onEvent(DownloadsEvent.RetryAll)
            advanceUntilIdle()
            assertEquals(listOf(narutoFailed.key), queue.retried)

            viewModel.onEvent(DownloadsEvent.Delete(completed.key))
            viewModel.onEvent(DownloadsEvent.CancelAll)
            viewModel.onEvent(DownloadsEvent.ClearCompleted)
            advanceUntilIdle()

            assertEquals(listOf("cancel", "retry", "retry", "delete /3", "cancelAll", "clearCompleted"), queue.calls)
        }

    @Test
    fun `move to top and bottom reorder the chapter inside its source`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.MoveToTop(queued.key))
            advanceUntilIdle()
            assertEquals(listOf(queued, downloading, narutoQueued, narutoFailed, completed).keys(), queue.reordered)

            viewModel.onEvent(DownloadsEvent.MoveToBottom(narutoQueued.key))
            advanceUntilIdle()
            assertEquals(listOf(downloading, queued, narutoFailed, narutoQueued, completed).keys(), queue.reordered)
        }

    @Test
    fun `a drop shows its order before the queue confirms it`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.Rearranged(listOf(narutoQueued.key, queued.key)))

            assertEquals(listOf("Bato.to", "MangaDex"), viewModel.queuedSources())

            advanceUntilIdle()

            assertEquals(listOf(downloading, narutoQueued, queued, narutoFailed, completed).keys(), queue.reordered)
        }

    @Test
    fun `a drop the queue refuses goes back`() =
        withViewModel { viewModel ->
            queue.failure = IOException("disk full")
            viewModel.onEvent(DownloadsEvent.Rearranged(listOf(narutoQueued.key, queued.key)))
            advanceUntilIdle()

            assertEquals(listOf("MangaDex", "Bato.to"), viewModel.queuedSources())
            assertTrue(viewModel.state.value.isActionFailed)
        }

    @Test
    fun `a move that keeps the order makes no queue call`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.MoveToTop(downloading.key))
            advanceUntilIdle()

            assertTrue(queue.calls.isEmpty())
        }

    @Test
    fun `series actions act on every chapter of the work`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.WorkMovedToTop(narutoGroup))
            advanceUntilIdle()
            assertEquals(listOf(narutoQueued, narutoFailed, downloading, queued, completed).keys(), queue.reordered)

            viewModel.onEvent(DownloadsEvent.WorkMovedToBottom(downloading.key.group))
            advanceUntilIdle()
            assertEquals(listOf(narutoQueued, narutoFailed, downloading, queued, completed).keys(), queue.reordered)

            viewModel.onEvent(DownloadsEvent.WorkCanceled(narutoGroup))
            advanceUntilIdle()
            assertEquals(listOf(narutoQueued.key, narutoFailed.key), queue.canceled)

            viewModel.onEvent(DownloadsEvent.WorkRetried(narutoGroup))
            advanceUntilIdle()
            assertEquals(listOf(narutoFailed.key), queue.retried)
        }

    @Test
    fun `cancel all for a series leaves its downloaded chapters`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.WorkCanceled(downloading.key.group))
            advanceUntilIdle()

            assertEquals(listOf(downloading.key, queued.key), queue.canceled)
        }

    @Test
    fun `reorder sorts the chapters of each work`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.Reorder(DownloadChapterOrder.NEWEST_FIRST))
            advanceUntilIdle()

            assertEquals(listOf(completed, queued, downloading, narutoFailed, narutoQueued).keys(), queue.reordered)
        }

    @Test
    fun `upload date reorder sorts the chapters of each work by upload time`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_NEWEST))
            advanceUntilIdle()

            assertEquals(
                listOf(downloading, completed, queued, narutoFailed, narutoQueued).keys(),
                queue.reordered,
            )
        }

    @Test
    fun `chapter number reorder sorts the chapters of each work by number`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING))
            advanceUntilIdle()

            assertEquals(
                listOf(queued, downloading, completed, narutoQueued, narutoFailed).keys(),
                queue.reordered,
            )
        }

    @Test
    fun `a failed action shows a notice instead of crashing`() =
        withViewModel { viewModel ->
            queue.failure = IOException("disk full")
            viewModel.onEvent(DownloadsEvent.CancelAll)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isActionFailed)

            viewModel.onEvent(DownloadsEvent.ActionFailureShown)

            assertFalse(viewModel.state.value.isActionFailed)
        }

    @Test
    fun `dismissing the swipe tip stores the J2K flag`() =
        withViewModel { viewModel ->
            assertTrue(viewModel.state.value.isSwipeTutorialShown)

            viewModel.onEvent(DownloadsEvent.SwipeTutorialDismissed)

            assertTrue(preferences.shownDownloadSwipeTutorial().get())
            assertFalse(viewModel.state.value.isSwipeTutorialShown)
        }

    @Test
    fun `a tip dismissed before does not show again`() =
        runTest(main.testDispatcher) {
            preferences.shownDownloadSwipeTutorial().set(true)
            val viewModel = DownloadsViewModel(queue = queue, preferences = preferences)

            advanceUntilIdle()

            assertFalse(viewModel.state.value.isSwipeTutorialShown)
        }

    @Test
    fun `a queue that cannot be read shows the error and reload tries again`() =
        runTest(main.testDispatcher) {
            var attempts = 0
            val failing =
                object : DownloadsQueue by queue {
                    override val snapshots =
                        flow {
                            attempts += 1

                            if (attempts == 1) throw IOException("unreadable")

                            emit(DownloadsSnapshot(listOf(queued)))
                        }
                }

            val viewModel = DownloadsViewModel(queue = failing, preferences = preferences)

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isLoadFailed)

            viewModel.onEvent(DownloadsEvent.Reloaded)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isLoadFailed)
            assertEquals(1, viewModel.state.value.sections.size)
        }

    private fun DownloadsViewModel.queuedSources(): List<String> {
        val queued = state.value.sections.first { section -> section.kind == DownloadSectionKind.QUEUED }

        return queued.sources.map { source -> source.name }
    }

    private fun List<DownloadItem>.keys(): List<DownloadItemKey> = map { item -> item.key }

    private fun withViewModel(block: suspend TestScope.(DownloadsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = DownloadsViewModel(queue = queue, preferences = preferences)

            advanceUntilIdle()
            block(viewModel)
        }
}
