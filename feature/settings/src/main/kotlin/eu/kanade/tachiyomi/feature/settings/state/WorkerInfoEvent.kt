package eu.kanade.tachiyomi.feature.settings.state

sealed interface WorkerInfoEvent {
    data class RunRequested(
        val worker: WorkerInfo,
    ) : WorkerInfoEvent

    data class CancelRequested(
        val worker: WorkerInfo,
    ) : WorkerInfoEvent

    data object ActionConfirmed : WorkerInfoEvent

    data object ActionDismissed : WorkerInfoEvent

    data object NoticeShown : WorkerInfoEvent
}
