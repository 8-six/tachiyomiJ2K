package eu.kanade.tachiyomi.feature.downloads.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeDownloadsStorage(
    var folders: List<DownloadFolderSize> = emptyList(),
) : DownloadsStorage {
    val folderState = MutableStateFlow(DownloadsFolder())
    val deleted = mutableListOf<Set<String>>()
    val picked = mutableListOf<String>()
    var scans = 0
    var usageFailure: Exception? = null
    var deleteFailure: Exception? = null
    var isFolderAccepted = true
    var isFolderReachable = true

    override val folder: Flow<DownloadsFolder> = folderState

    override suspend fun isReachable(): Boolean = isFolderReachable

    override suspend fun usage(): List<DownloadFolderSize> {
        scans += 1
        usageFailure?.let { error -> throw error }

        return folders
    }

    override suspend fun delete(ids: Set<String>) {
        deleteFailure?.let { error -> throw error }
        deleted.add(ids)
        folders = folders.filterNot { folder -> folder.id in ids }
    }

    override suspend fun selectFolder(treeUri: String): Boolean {
        picked.add(treeUri)

        if (isFolderAccepted) folderState.value = DownloadsFolder(path = treeUri, isRestartNeeded = true)

        return isFolderAccepted
    }
}
