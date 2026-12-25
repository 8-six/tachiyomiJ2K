package eu.kanade.tachiyomi.feature.downloads.state

sealed interface DownloadsEvent {
    /** An event the queue carries out as it is. */
    sealed interface QueueAction : DownloadsEvent

    /** An event that gives the queue a new order. */
    sealed interface OrderChange : DownloadsEvent

    data object PauseToggled : DownloadsEvent

    data object CancelAll : QueueAction

    data object ClearCompleted : QueueAction

    /** Queues every failed chapter again. */
    data object RetryAll : QueueAction

    data class Cancel(
        val key: DownloadItemKey,
    ) : QueueAction

    data class Retry(
        val key: DownloadItemKey,
    ) : QueueAction

    data class Delete(
        val key: DownloadItemKey,
    ) : QueueAction

    /** Cancels the work's chapters that are not downloaded yet, as J2K's "Cancel all for this series". */
    data class WorkCanceled(
        val group: DownloadGroupKey,
    ) : QueueAction

    data class WorkRetried(
        val group: DownloadGroupKey,
    ) : QueueAction

    data class Reorder(
        val order: DownloadChapterOrder,
    ) : OrderChange

    data class MoveToTop(
        val key: DownloadItemKey,
    ) : OrderChange

    data class MoveToBottom(
        val key: DownloadItemKey,
    ) : OrderChange

    data class WorkMovedToTop(
        val group: DownloadGroupKey,
    ) : OrderChange

    data class WorkMovedToBottom(
        val group: DownloadGroupKey,
    ) : OrderChange

    /** A drag, or its accessible move, put [keys] in this order; the rest of the queue keeps its places. */
    data class Rearranged(
        val keys: List<DownloadItemKey>,
    ) : OrderChange

    data object SwipeTutorialDismissed : DownloadsEvent

    data object ActionFailureShown : DownloadsEvent

    data object Reloaded : DownloadsEvent
}
