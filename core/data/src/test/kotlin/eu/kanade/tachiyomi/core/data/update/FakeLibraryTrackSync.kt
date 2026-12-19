package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync

/** Records the works the update asked the trackers about. */
internal class FakeLibraryTrackSync : LibraryTrackSync {
    val refreshed = mutableListOf<WorkKey>()
    val synced = mutableListOf<WorkKey>()

    override suspend fun refresh(key: WorkKey) {
        refreshed += key
    }

    override suspend fun syncProgress(key: WorkKey) {
        synced += key
    }
}
