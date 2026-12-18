package eu.kanade.tachiyomi.feature.settings.state

import android.os.Looper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private val LIBRARY =
    WorkerInfo(
        id = "library",
        kind = WorkerKind.LIBRARY_UPDATE,
        state = WorkerState.ENQUEUED,
        nextRunMillis = 2_000L,
        isRunnable = true,
    )
private val DOWNLOADS = WorkerInfo(id = "downloads", kind = WorkerKind.DOWNLOADS, state = WorkerState.RUNNING)
private val BACKUP = WorkerInfo(id = "backup", kind = WorkerKind.BACKUP, state = WorkerState.SUCCEEDED)

@RunWith(RobolectricTestRunner::class)
class WorkerInfoViewModelTest {
    private val source = FakeWorkerInfoSource()
    private val viewModel = WorkerInfoViewModel(source)

    @Test
    fun `the list loads from WorkManager and follows its changes`() {
        assertTrue(viewModel.state.value.isLoading)

        source.emit(listOf(LIBRARY))
        idle()

        assertFalse(viewModel.state.value.isLoading)
        assertEquals(listOf(LIBRARY), viewModel.state.value.workers)

        source.emit(listOf(LIBRARY, DOWNLOADS, BACKUP))
        idle()

        assertEquals(listOf(LIBRARY), viewModel.state.value.workersIn(WorkerGroup.ENQUEUED))
        assertEquals(listOf(DOWNLOADS), viewModel.state.value.workersIn(WorkerGroup.RUNNING))
        assertEquals(listOf(BACKUP), viewModel.state.value.workersIn(WorkerGroup.FINISHED))
    }

    @Test
    fun `queued works are listed by their next run`() {
        val later = LIBRARY.copy(id = "later", nextRunMillis = 9_000L)
        val blocked = LIBRARY.copy(id = "blocked", state = WorkerState.BLOCKED, nextRunMillis = null)

        source.emit(listOf(blocked, later, LIBRARY))
        idle()

        assertEquals(listOf(LIBRARY, later, blocked), viewModel.state.value.workersIn(WorkerGroup.ENQUEUED))
    }

    @Test
    fun `run asks first and starts the job only on confirmation`() {
        source.emit(listOf(LIBRARY))
        idle()

        viewModel.onEvent(WorkerInfoEvent.RunRequested(LIBRARY))

        assertEquals(WorkerAction(LIBRARY, WorkerActionType.RUN), viewModel.state.value.pendingAction)
        assertTrue(source.runs.isEmpty())

        viewModel.onEvent(WorkerInfoEvent.ActionConfirmed)
        idle()

        assertEquals(listOf("library"), source.runs)
        assertNull(viewModel.state.value.pendingAction)
        assertEquals(WorkerInfoNotice.STARTED, viewModel.state.value.notice)

        viewModel.onEvent(WorkerInfoEvent.NoticeShown)

        assertNull(viewModel.state.value.notice)
    }

    @Test
    fun `a job the app cannot start says so`() {
        source.isRunAccepted = false

        viewModel.onEvent(WorkerInfoEvent.RunRequested(LIBRARY))
        viewModel.onEvent(WorkerInfoEvent.ActionConfirmed)
        idle()

        assertEquals(WorkerInfoNotice.NOT_STARTED, viewModel.state.value.notice)
    }

    @Test
    fun `cancel asks first and a dismissed dialog cancels nothing`() {
        viewModel.onEvent(WorkerInfoEvent.CancelRequested(DOWNLOADS))

        assertEquals(WorkerAction(DOWNLOADS, WorkerActionType.CANCEL), viewModel.state.value.pendingAction)

        viewModel.onEvent(WorkerInfoEvent.ActionDismissed)
        viewModel.onEvent(WorkerInfoEvent.ActionConfirmed)
        idle()

        assertNull(viewModel.state.value.pendingAction)
        assertTrue(source.cancels.isEmpty())

        viewModel.onEvent(WorkerInfoEvent.CancelRequested(DOWNLOADS))
        viewModel.onEvent(WorkerInfoEvent.ActionConfirmed)
        idle()

        assertEquals(listOf("downloads"), source.cancels)
        assertEquals(WorkerInfoNotice.CANCELLED, viewModel.state.value.notice)
    }

    @Test
    fun `a finished work cannot be cancelled and a job without a runner cannot be run`() {
        viewModel.onEvent(WorkerInfoEvent.CancelRequested(BACKUP))

        assertNull(viewModel.state.value.pendingAction)

        viewModel.onEvent(WorkerInfoEvent.RunRequested(DOWNLOADS))

        assertNull(viewModel.state.value.pendingAction)
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }
}
