package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.core.track.sync.TrackSyncConditions
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.feature.tracking.state.TrackRefresher
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.coroutines.cancellation.CancellationException

/** The tracking sheet's refresh, over the app's one [TrackSyncer] so it never races a reader's or library's update. */
internal class AppTrackRefresher(
    private val syncer: TrackSyncer,
    private val metadata: TrackMetadataSync,
    private val conditions: TrackSyncConditions,
) : TrackRefresher {
    private val logger = Logger.getLogger(AppTrackRefresher::class.java.name)

    override val isOnline: Boolean
        get() = conditions.isOnline

    override suspend fun refresh(
        key: WorkKey,
        syncId: Int,
    ) {
        syncer.refresh(key, syncId)
    }

    // The trackers were already read: whatever goes wrong with the details must not fail the refresh.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun syncDetails(key: WorkKey) {
        try {
            metadata.syncOnRefresh(key)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Syncing details after a refresh failed", error)
        }
    }
}
