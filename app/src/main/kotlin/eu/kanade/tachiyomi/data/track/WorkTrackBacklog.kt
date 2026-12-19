package eu.kanade.tachiyomi.data.track

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.sync.TrackBacklog
import java.util.concurrent.TimeUnit

/**
 * The backlog in J2K's `pref_tracking_for_online`, flushed by [DelayedTrackingUpdateWorker] once the device is
 * online. [workManager] is read only when a flush is scheduled, since the app builds the tracker sync before
 * WorkManager is ready.
 */
class WorkTrackBacklog(
    private val preferences: Preferences,
    private val workManager: () -> WorkManager,
) : TrackBacklog {
    override fun entries(): Set<String> = preferences.trackingsToAddOnline().get()

    override fun save(entries: Set<String>) {
        preferences.trackingsToAddOnline().set(entries)
    }

    // KEEP: a waiting flush already sends every entry, the new one included.
    override fun scheduleFlush() {
        workManager().enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request())
    }

    companion object {
        const val WORK_NAME = "DelayedTrackingUpdate"
        const val TAG = "DelayedTrackingUpdate"
        const val BACKOFF_SECONDS = 20L

        fun request(): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<DelayedTrackingUpdateWorker>()
                .addTag(TAG)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build()
    }
}
