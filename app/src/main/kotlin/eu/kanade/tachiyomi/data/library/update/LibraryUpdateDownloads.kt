package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters

/** What an update changes in the downloads once it has written the chapters. */
interface LibraryUpdateDownloads {
    /** Queues the new chapters the download rules allow; returns how many were queued. */
    suspend fun downloadNewChapters(updates: List<LibraryUpdateNewChapters>): Int

    /** Deletes the downloads of chapters the sources stopped listing, unless the user keeps them. */
    suspend fun deleteRemovedChapters(removed: Map<WorkKey, List<String>>): Int
}
