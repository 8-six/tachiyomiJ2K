package eu.kanade.tachiyomi.feature.downloads.state

sealed interface DownloadStorageEvent {
    data class FolderToggled(
        val id: String,
    ) : DownloadStorageEvent

    data object DeleteClicked : DownloadStorageEvent

    data object DeleteConfirmed : DownloadStorageEvent

    data object DeleteDismissed : DownloadStorageEvent

    /** The system folder picker closed; [treeUri] is null when the user backed out. */
    data class FolderPicked(
        val treeUri: String?,
    ) : DownloadStorageEvent

    data object Refreshed : DownloadStorageEvent

    data object NoticeShown : DownloadStorageEvent
}
