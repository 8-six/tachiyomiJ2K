package eu.kanade.tachiyomi.feature.downloads.state

import kotlinx.coroutines.flow.Flow

/** The downloads folder and the space it uses; the app backs it with its download storage. */
interface DownloadsStorage {
    val folder: Flow<DownloadsFolder>

    /** Whether the folder answers now; one that was deleted or whose card is out does not, and reads as empty. */
    suspend fun isReachable(): Boolean

    /** Walks the whole downloads folder; implementations run it off the main thread. */
    suspend fun usage(): List<DownloadFolderSize>

    /** Deletes the folders with these ids, with their queued chapters and download index entries. */
    suspend fun delete(ids: Set<String>)

    /** Takes a persistable grant on a tree the system picker returned and stores it; false when it was refused. */
    suspend fun selectFolder(treeUri: String): Boolean
}
