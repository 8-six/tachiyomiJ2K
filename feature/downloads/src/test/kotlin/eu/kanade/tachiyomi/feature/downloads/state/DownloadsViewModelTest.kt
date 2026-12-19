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

    private val downloading = item("1", DownloadItemStatus.DOWNLOADING, sourceOrder = 3)
    private val queued = item("2", sourceOrder = 2)
    private val narutoQueued = naruto("10", sourceOrder = 9)
    private val narutoFailed = naruto("11", DownloadItemStatus.ERROR, sourceOrder = 8)
    private val completed = item("3", DownloadItemStatus.DOWNLOADED, sourceOrder = 1)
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

            viewModel.onEvent(DownloadsEvent.Delete(completed.key))
            viewModel.onEvent(DownloadsEvent.CancelAll)
            viewModel.onEvent(DownloadsEvent.ClearCompleted)
            advanceUntilIdle()

            assertEquals(listOf("cancel", "retry", "delete /3", "cancelAll", "clearCompleted"), queue.calls)
        }

    @Test
    fun `move to top and bottom reorder the whole queue`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadsEvent.MoveToTop(narutoQueued.key))
            advanceUntilIdle()
            assertEquals(listOf(narutoQueued, downloading, queued, narutoFailed, completed).keys(), queue.reordered)

            viewModel.onEvent(DownloadsEvent.MoveToBottom(downloading.key))
            advanceUntilIdle()
            assertEquals(listOf(queued, narutoQueued, narutoFailed, completed, downloading).keys(), queue.reordered)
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

    private fun List<DownloadItem>.keys(): List<DownloadItemKey> = map { item -> item.key }

    private fun withViewModel(block: suspend TestScope.(DownloadsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = DownloadsViewModel(queue = queue, preferences = preferences)

            advanceUntilIdle()
            block(viewModel)
        }
}
