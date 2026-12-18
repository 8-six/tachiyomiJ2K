package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.delay

/** Treats every chapter as new unless [results] says otherwise; [written] holds only writes that completed. */
internal class FakeChapterSync(
    private val writeDelayMillis: Long = 0L,
) : LibraryChapterSync {
    val results = mutableMapOf<WorkKey, ChapterSyncResult>()
    val written = mutableListOf<WorkKey>()
    val fetchedAt = mutableListOf<Long>()
    val detailsWritten = mutableListOf<Pair<WorkKey, Boolean>>()
    val coversWritten = mutableListOf<Pair<WorkKey, String>>()

    override suspend fun syncChapters(
        key: WorkKey,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult {
        delay(writeDelayMillis)
        written += key
        this.fetchedAt += fetchedAt

        return results[key] ?: ChapterSyncResult(added = chapters.map { chapter -> chapter.path })
    }

    override suspend fun updateDetails(
        key: WorkKey,
        details: SourceWorkDetails,
        refreshCover: Boolean,
    ): Boolean {
        detailsWritten += key to refreshCover

        return true
    }

    override suspend fun updateCover(
        key: WorkKey,
        thumbnailUrl: String,
    ): Boolean {
        coversWritten += key to thumbnailUrl

        return true
    }
}
