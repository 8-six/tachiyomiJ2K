package eu.kanade.tachiyomi.ui.navigation

import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The empty Recents tab of the navigation tests lists no chapters, so it has no download to show or run. */
internal object UnusedRecentsDownloads : RecentsDownloads {
    override val queue: Flow<RecentsQueue?> = flowOf(null)

    override fun states(chapters: Set<RecentsDownloadChapter>): Flow<Map<RecentsDownloadChapter, ChapterDownload>> =
        flowOf(emptyMap())

    override suspend fun run(request: RecentsDownloadRequest) = Unit
}
