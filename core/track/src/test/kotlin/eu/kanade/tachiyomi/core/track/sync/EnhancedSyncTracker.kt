package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackStore

/** A [SyncTracker] tied to a source, as Komga or Kavita, whose progress always syncs both ways. */
internal class EnhancedSyncTracker(
    id: Int,
    store: TrackStore,
) : SyncTracker(id, store),
    EnhancedTrackService {
    override val acceptedSources: List<String> = emptyList()

    override fun loginNoop() {
        logIn()
    }

    override suspend fun match(workUrl: String): TrackSearch? = null
}
