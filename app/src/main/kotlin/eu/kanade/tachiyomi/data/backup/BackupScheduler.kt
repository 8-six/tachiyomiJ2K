package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.time.Duration

/** Schedules J2K's automatic backup from `backup_interval` (hours; 0 manual), and follows its changes. */
@SingleIn(AppScope::class)
@Inject
class BackupScheduler(
    private val application: Application,
    private val preferences: Preferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(application) }

    fun startScheduling() {
        schedule(preferences.backupInterval().get())
        scope.launch {
            preferences
                .backupInterval()
                .changes()
                .drop(1)
                .catch { error -> Log.w(TAG, "Cannot observe the backup interval", error) }
                .collect { interval -> schedule(interval) }
        }
    }

    internal fun schedule(intervalHours: Int) {
        if (intervalHours <= 0) {
            workManager.cancelUniqueWork(WORK_NAME)
        } else {
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest(intervalHours),
            )
        }
    }

    companion object {
        const val TAG = "backup_creator"
        const val WORK_NAME = "backup_creator_auto"
        private const val FLEX_MINUTES = 10L

        /** J2K's request: the interval with ten minutes of flex, only while the battery is not low. */
        internal fun periodicRequest(intervalHours: Int): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<BackupWorker>(
                repeatInterval = Duration.ofHours(intervalHours.toLong()),
                flexTimeInterval = Duration.ofMinutes(FLEX_MINUTES),
            ).addTag(TAG)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
    }
}
