package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

@Immutable
data class DownloadStorageUiState(
    val isLoading: Boolean = true,
    val folder: DownloadsFolder = DownloadsFolder(),
    /** The folder does not answer, so nothing can be said about what it holds. */
    val isFolderMissing: Boolean = false,
    val folders: List<DownloadFolderSize> = emptyList(),
    val selected: Set<String> = emptySet(),
    val isConfirmingDelete: Boolean = false,
    val isDeleting: Boolean = false,
    val notice: DownloadStorageNotice? = null,
) {
    val totalBytes: Long
        get() = folders.sumOf { folder -> folder.bytes }

    val selectedBytes: Long
        get() = folders.filter { folder -> folder.id in selected }.sumOf { folder -> folder.bytes }
}

fun DownloadStorageUiState.reduce(event: DownloadStorageEvent): DownloadStorageUiState =
    when (event) {
        is DownloadStorageEvent.FolderToggled -> {
            copy(selected = if (event.id in selected) selected - event.id else selected + event.id)
        }

        DownloadStorageEvent.DeleteClicked -> {
            copy(isConfirmingDelete = selected.isNotEmpty())
        }

        DownloadStorageEvent.DeleteConfirmed -> {
            copy(isConfirmingDelete = false, isDeleting = selected.isNotEmpty())
        }

        DownloadStorageEvent.DeleteDismissed -> {
            copy(isConfirmingDelete = false)
        }

        DownloadStorageEvent.Refreshed -> {
            copy(isLoading = true)
        }

        DownloadStorageEvent.NoticeShown -> {
            copy(notice = null)
        }

        is DownloadStorageEvent.FolderPicked -> {
            this
        }
    }

/** A new scan keeps only the selections that still exist. */
fun DownloadStorageUiState.withUsage(usage: List<DownloadFolderSize>): DownloadStorageUiState {
    val ids = usage.mapTo(mutableSetOf()) { folder -> folder.id }

    return copy(isLoading = false, folders = usage, selected = selected.intersect(ids))
}
