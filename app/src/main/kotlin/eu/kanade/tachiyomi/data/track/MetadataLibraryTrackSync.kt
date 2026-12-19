package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync

/**
 * The library update's tracker steps, then J2K's "Keep details in sync": once tracking is read again, the work's
 * details are synced from its trackers when the tracker details ask for it.
 */
internal class MetadataLibraryTrackSync(
    private val tracking: LibraryTrackSync,
    private val metadata: TrackMetadataSync,
) : LibraryTrackSync {
    override suspend fun refresh(key: WorkKey) {
        tracking.refresh(key)
        metadata.syncOnRefresh(key)
    }

    override suspend fun syncProgress(key: WorkKey) {
        tracking.syncProgress(key)
    }
}
