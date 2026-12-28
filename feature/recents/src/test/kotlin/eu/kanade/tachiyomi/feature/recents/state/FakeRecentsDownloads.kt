package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.domain.download.ChapterDownload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** A queue the tests set by hand; it records what the ViewModels ask of it. */
internal class FakeRecentsDownloads : RecentsDownloads {
    override val queue = MutableStateFlow<RecentsQueue?>(null)
    val chapterStates = MutableStateFlow<Map<RecentsDownloadChapter, ChapterDownload>>(emptyMap())
    val requestedSets = mutableListOf<Set<RecentsDownloadChapter>>()
    val requests = mutableListOf<RecentsDownloadRequest>()

    override fun states(chapters: Set<RecentsDownloadChapter>): Flow<Map<RecentsDownloadChapter, ChapterDownload>> {
        requestedSets += chapters

        return chapterStates.map { states -> states.filterKeys { chapter -> chapter in chapters } }
    }

    override suspend fun run(request: RecentsDownloadRequest) {
        requests += request
    }
}
