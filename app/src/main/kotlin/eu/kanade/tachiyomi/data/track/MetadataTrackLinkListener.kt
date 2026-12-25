package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.feature.tracking.state.TrackLinkListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's "Sync details when adding a tracker": after the sheet links a work, its details are synced in the app's scope,
 * so closing the sheet doesn't stop it. A tracker that fails is skipped by the sync; a failed cover only warns.
 */
internal class MetadataTrackLinkListener(
    private val metadata: TrackMetadataSync,
    private val scope: CoroutineScope,
) : TrackLinkListener {
    private val logger = Logger.getLogger(MetadataTrackLinkListener::class.java.name)

    // The tracker is linked by now, and nobody waits for the details: whatever goes wrong must not end the app.
    @Suppress("TooGenericExceptionCaught")
    override fun onLinked(
        key: WorkKey,
        syncId: Int,
    ) {
        scope.launch {
            try {
                metadata.syncAfterLink(key, syncId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(Level.WARNING, "Syncing details after linking tracker $syncId failed", error)
            }
        }
    }
}
