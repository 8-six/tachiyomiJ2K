package eu.kanade.tachiyomi.feature.downloads.state

import kotlinx.coroutines.flow.Flow

/** The download queue the screen reads and edits; the app backs it with its download manager and worker. */
interface DownloadsQueue {
    val snapshots: Flow<DownloadsSnapshot>

    suspend fun pause()

    suspend fun resume()

    /** Drops chapters that are not downloaded yet from the queue. */
    suspend fun cancel(keys: List<DownloadItemKey>)

    suspend fun cancelAll()

    suspend fun retry(keys: List<DownloadItemKey>)

    /** Deletes a downloaded chapter's files and drops it from the list. */
    suspend fun delete(key: DownloadItemKey)

    /** Applies the order of [keys]; chapters it leaves out keep their order after them. */
    suspend fun reorder(keys: List<DownloadItemKey>)

    /** Drops downloaded chapters from the list and keeps their files. */
    suspend fun clearCompleted()
}
