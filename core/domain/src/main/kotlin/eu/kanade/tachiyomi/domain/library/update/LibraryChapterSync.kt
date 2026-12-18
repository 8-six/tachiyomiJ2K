package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Writes what a source returned for one work. Each call is one transaction: it lands whole or not at all. */
interface LibraryChapterSync {
    /** Returns null when the work is not stored. An empty [chapters] list changes nothing. */
    suspend fun syncChapters(
        key: WorkKey,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult?

    /** Stores the source's details; the cover URL only changes when [refreshCover] is true or none is stored. */
    suspend fun updateDetails(
        key: WorkKey,
        details: SourceWorkDetails,
        refreshCover: Boolean,
    ): Boolean

    /** Stores [thumbnailUrl] as the cover; false when the work is not stored. */
    suspend fun updateCover(
        key: WorkKey,
        thumbnailUrl: String,
    ): Boolean
}
