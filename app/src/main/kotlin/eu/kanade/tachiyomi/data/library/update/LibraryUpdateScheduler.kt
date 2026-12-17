package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.DEVICE_BATTERY_NOT_LOW
import eu.kanade.tachiyomi.core.preferences.DEVICE_CHARGING
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Schedules the automatic update from J2K's interval and device restrictions, and queues manual ones. A manual
 * request while another runs is appended and runs after it: the engine cannot take works into a running update, as
 * J2K's extra manga did. A request equal to one that already waits or runs is dropped.
 */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
class LibraryUpdateScheduler(
    private val application: Application,
    private val preferences: Preferences,
    private val runState: LibraryUpdateRunState,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LibraryUpdateStarter {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(application) }

    fun startScheduling() {
        schedulePeriodic()
        scope.launch {
            combine(
                preferences.libraryUpdateInterval().changes(),
                preferences.libraryUpdateDeviceRestriction().changes(),
            ) { _, _ -> }
                .drop(1)
                .catch { error -> Log.w(TAG, "Cannot observe the library update schedule preferences", error) }
                .collect { schedulePeriodic() }
        }
    }

    override fun start(request: LibraryUpdateRequest): Boolean {
        val isDropped = request.isAutomatic && runState.current.value != null
        val isQueued = !isDropped && runState.queue(request)

        if (isQueued) {
            val keysTicket = if (request.isKeysInline) null else runState.holdKeys(request.keys)
            val work = manualRequest(request, keysTicket)

            scope.launch(ioDispatcher) {
                workManager.enqueueUniqueWork(MANUAL_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, work)
            }
        }

        return isQueued
    }

    /** Cancels the running update and every queued one. A stopped automatic run comes back one interval later. */
    override fun stop() {
        val isAutomaticRunning = runState.current.value?.isAutomatic == true

        runState.clearQueued()
        workManager.cancelUniqueWork(MANUAL_WORK_NAME)

        if (isAutomaticRunning) {
            workManager.cancelUniqueWork(AUTO_WORK_NAME)
            schedulePeriodic(isDelayed = true)
        }
    }

    internal fun schedulePeriodic(isDelayed: Boolean = false) {
        val interval = preferences.libraryUpdateInterval().get()

        if (interval <= 0) {
            workManager.cancelUniqueWork(AUTO_WORK_NAME)
        } else {
            workManager.enqueueUniquePeriodicWork(
                AUTO_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest(intervalHours = interval.toLong(), isDelayed = isDelayed),
            )
        }
    }

    internal fun periodicRequest(
        intervalHours: Long,
        isDelayed: Boolean,
    ): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<LibraryUpdateWorker>(
            repeatInterval = Duration.ofHours(intervalHours),
            flexTimeInterval = Duration.ofMinutes(FLEX_MINUTES),
        ).addTag(TAG)
            .setConstraints(libraryUpdateConstraints(preferences.libraryUpdateDeviceRestriction().get()))
            .setInputData(LibraryUpdateRequest(isAutomatic = true).toInputData())
            .apply { if (isDelayed) setInitialDelay(intervalHours, TimeUnit.HOURS) }
            .build()

    private fun manualRequest(
        request: LibraryUpdateRequest,
        keysTicket: String?,
    ): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<LibraryUpdateWorker>()
            .addTag(TAG)
            .setInputData(request.toInputData(keysTicket))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

    companion object {
        const val TAG = "library_update"
        const val AUTO_WORK_NAME = "library_update_auto"
        const val MANUAL_WORK_NAME = "library_update_manual"
        private const val FLEX_MINUTES = 10L
    }
}

internal fun libraryUpdateConstraints(restrictions: Set<String>): Constraints {
    val networkType = if (DEVICE_ONLY_ON_WIFI in restrictions) NetworkType.UNMETERED else NetworkType.CONNECTED

    return Constraints
        .Builder()
        .setRequiredNetworkType(networkType)
        .setRequiresCharging(DEVICE_CHARGING in restrictions)
        .setRequiresBatteryNotLow(DEVICE_BATTERY_NOT_LOW in restrictions)
        .build()
}
