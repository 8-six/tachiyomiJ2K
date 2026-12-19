package eu.kanade.tachiyomi.data.track

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer

/** The syncer is lazy: the WorkManager configuration builds this factory at startup, before any tracker is needed. */
@Inject
class DelayedTrackingUpdateWorkerFactory(
    private val syncer: Lazy<TrackSyncer>,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == DelayedTrackingUpdateWorker::class.java.name) {
            DelayedTrackingUpdateWorker(context = appContext, params = workerParameters, syncer = syncer.value)
        } else {
            null
        }
}
