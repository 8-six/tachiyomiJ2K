package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

private val PendingKinds = setOf(DownloadSectionKind.DOWNLOADING, DownloadSectionKind.QUEUED)

@Immutable
data class DownloadsUiState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val sections: List<DownloadSection> = emptyList(),
    val isPaused: Boolean = false,
    val isWaitingForWifi: Boolean = false,
    /** J2K's one-time tip that a queued chapter can be swiped away; shown while the queue has pending chapters. */
    val isSwipeTutorialPending: Boolean = false,
    /** A queue action threw, until its snackbar is shown. */
    val isActionFailed: Boolean = false,
) {
    val hasPending: Boolean
        get() = sections.any { section -> section.kind in PendingKinds }

    val hasFailed: Boolean
        get() = sections.any { section -> section.kind == DownloadSectionKind.ERROR }

    val hasCancelable: Boolean
        get() = hasPending || hasFailed

    val hasCompleted: Boolean
        get() = sections.any { section -> section.kind == DownloadSectionKind.COMPLETED }

    val isEmpty: Boolean
        get() = sections.isEmpty()

    val phase: DownloadsPhase
        get() =
            when {
                isLoading -> DownloadsPhase.LOADING
                isLoadFailed -> DownloadsPhase.FAILED
                isEmpty -> DownloadsPhase.EMPTY
                else -> DownloadsPhase.QUEUE
            }

    val isSwipeTutorialShown: Boolean
        get() = isSwipeTutorialPending && hasPending
}

fun DownloadsUiState.reduce(event: DownloadsEvent): DownloadsUiState =
    when (event) {
        DownloadsEvent.SwipeTutorialDismissed -> copy(isSwipeTutorialPending = false)

        DownloadsEvent.ActionFailureShown -> copy(isActionFailed = false)

        DownloadsEvent.Reloaded -> copy(isLoading = true, isLoadFailed = false)

        // J2K flips the pause button at once; the queue state confirms it.
        DownloadsEvent.PauseToggled -> copy(isPaused = !isPaused)

        is DownloadsEvent.QueueAction,
        is DownloadsEvent.OrderChange,
        -> this
    }

/** The UI state for a new queue snapshot; the transient flags stay as they are. */
fun DownloadsUiState.withSnapshot(snapshot: DownloadsSnapshot): DownloadsUiState =
    copy(
        isLoading = false,
        isLoadFailed = false,
        sections = DownloadSectionsBuilder.build(snapshot.items),
        isPaused = snapshot.isPaused,
        isWaitingForWifi = snapshot.isWaitingForWifi,
    )
