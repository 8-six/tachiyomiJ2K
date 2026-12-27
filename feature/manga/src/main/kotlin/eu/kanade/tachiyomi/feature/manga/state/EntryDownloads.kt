package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import kotlinx.coroutines.flow.Flow

/** The download queue as the details screen uses it; the app backs it with its download manager. */
interface EntryDownloads {
    /**
     * The state of each of [chapterPaths] of [key], again whenever the queue or the downloaded files change. Chapters
     * that cannot be downloaded, such as those of the local source, are left out.
     */
    fun states(
        key: WorkKey,
        chapterPaths: Set<String>,
    ): Flow<Map<String, ChapterDownload>>

    suspend fun run(
        key: WorkKey,
        chapterPaths: List<String>,
        action: ChapterDownloadAction,
    )

    /** Deletes the files of [chapterPaths], which the source no longer lists and the library no longer stores. */
    suspend fun deleteRemoved(
        key: WorkKey,
        chapterPaths: List<String>,
    )
}
