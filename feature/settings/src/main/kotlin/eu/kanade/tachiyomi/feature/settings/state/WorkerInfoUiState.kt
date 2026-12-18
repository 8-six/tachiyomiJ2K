package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

@Immutable
data class WorkerInfoUiState(
    val isLoading: Boolean = true,
    val workers: List<WorkerInfo> = emptyList(),
    /** The action the confirmation dialog asks about; null when no dialog shows. */
    val pendingAction: WorkerAction? = null,
    val notice: WorkerInfoNotice? = null,
)

/** The works of [group], queued ones by their next run first. */
fun WorkerInfoUiState.workersIn(group: WorkerGroup): List<WorkerInfo> =
    workers
        .filter { worker -> worker.state.group == group }
        .sortedBy { worker -> worker.nextRunMillis ?: Long.MAX_VALUE }
