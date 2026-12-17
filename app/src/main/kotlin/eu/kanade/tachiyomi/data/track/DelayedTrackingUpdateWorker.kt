package eu.kanade.tachiyomi.data.track

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer

/** J2K's `DelayedTrackingUpdateJob`: sends the tracker updates that waited for the network, retrying what is left. */
class DelayedTrackingUpdateWorker(
    context: Context,
    params: WorkerParameters,
    private val syncer: TrackSyncer,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (syncer.flushBacklog()) Result.success() else Result.retry()
}
