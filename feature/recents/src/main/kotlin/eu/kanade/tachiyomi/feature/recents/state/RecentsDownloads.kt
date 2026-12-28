package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.domain.download.ChapterDownload
import kotlinx.coroutines.flow.Flow

/** The download queue as the Recents screens use it; the app backs it with its download manager. */
interface RecentsDownloads {
    /** Null while nothing waits to be downloaded. */
    val queue: Flow<RecentsQueue?>

    /**
     * The state of each of [chapters], again whenever the queue or the downloaded files change. A chapter that cannot
     * be downloaded, such as one of the local source or of a source that is not installed, is left out.
     */
    fun states(chapters: Set<RecentsDownloadChapter>): Flow<Map<RecentsDownloadChapter, ChapterDownload>>

    suspend fun run(request: RecentsDownloadRequest)
}
