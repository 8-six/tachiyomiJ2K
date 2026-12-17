package eu.kanade.tachiyomi.feature.browse.state

sealed interface LocalFoldersEvent {
    /** A tree came back from the system folder picker. */
    data class FolderPicked(
        val uri: String,
    ) : LocalFoldersEvent

    data class FolderRemoved(
        val uri: String,
    ) : LocalFoldersEvent

    /** The screen came back to the front: a grant may have been revoked meanwhile. */
    data object Resumed : LocalFoldersEvent

    data object NoticeShown : LocalFoldersEvent
}
