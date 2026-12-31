package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** The library's way into the download queue, so the selection can download and delete chapters. */
interface LibraryDownloads {
    /** Queues [amount] of the chapters of each work and says how many went in. */
    suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): Int

    /** Cancels the queued chapters of [keys] and deletes their downloaded ones; returns the deleted count. */
    suspend fun deleteDownloads(keys: Set<WorkKey>): Int

    /** Deletes as [deleteDownloads] does, outliving the library screen, so a removal left pending still settles. */
    fun deleteDownloadsDetached(keys: Set<WorkKey>)
}
