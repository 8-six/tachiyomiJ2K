package eu.kanade.tachiyomi.feature.settings.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * J2K's WorkerInfoController: the app's works as WorkManager reports them, live. Running a job now or cancelling a
 * work asks first, as either changes what the app does in the background.
 */
@Inject
class WorkerInfoViewModel(
    private val source: WorkerInfoSource,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkerInfoUiState())

    val state: StateFlow<WorkerInfoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            source.workers().collect { workers ->
                _state.update { state -> state.copy(isLoading = false, workers = workers) }
            }
        }
    }

    fun onEvent(event: WorkerInfoEvent) {
        when (event) {
            is WorkerInfoEvent.RunRequested -> {
                if (event.worker.isRunnable) ask(WorkerAction(event.worker, WorkerActionType.RUN))
            }

            is WorkerInfoEvent.CancelRequested -> {
                if (event.worker.isCancellable) ask(WorkerAction(event.worker, WorkerActionType.CANCEL))
            }

            WorkerInfoEvent.ActionConfirmed -> {
                confirm()
            }

            WorkerInfoEvent.ActionDismissed -> {
                _state.update { state -> state.copy(pendingAction = null) }
            }

            WorkerInfoEvent.NoticeShown -> {
                _state.update { state -> state.copy(notice = null) }
            }
        }
    }

    private fun ask(action: WorkerAction) {
        _state.update { state -> state.copy(pendingAction = action) }
    }

    private fun confirm() {
        val action = _state.value.pendingAction ?: return

        _state.update { state -> state.copy(pendingAction = null) }
        viewModelScope.launch {
            val notice =
                when (action.type) {
                    WorkerActionType.RUN -> {
                        if (source.run(action.worker.id)) WorkerInfoNotice.STARTED else WorkerInfoNotice.NOT_STARTED
                    }

                    WorkerActionType.CANCEL -> {
                        source.cancel(action.worker.id)
                        WorkerInfoNotice.CANCELLED
                    }
                }

            _state.update { state -> state.copy(notice = notice) }
        }
    }
}
