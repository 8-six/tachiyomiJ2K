package eu.kanade.tachiyomi.feature.recents.state

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** A queue the tests set by hand; it records what the ViewModels ask of it. */
internal class FakeRecentsDownloads : RecentsDownloads {
    val queue = MutableStateFlow<Map<RecentsDownloadChapter, RecentsChapterDownload>>(emptyMap())
    val requestedSets = mutableListOf<Set<RecentsDownloadChapter>>()
    val requests = mutableListOf<RecentsDownloadRequest>()

    override fun states(
        chapters: Set<RecentsDownloadChapter>,
    ): Flow<Map<RecentsDownloadChapter, RecentsChapterDownload>> {
        requestedSets += chapters

        return queue.map { states -> states.filterKeys { chapter -> chapter in chapters } }
    }

    override suspend fun run(request: RecentsDownloadRequest) {
        requests += request
    }
}
