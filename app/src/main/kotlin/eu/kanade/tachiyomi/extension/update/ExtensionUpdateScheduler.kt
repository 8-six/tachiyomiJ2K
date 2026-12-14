package eu.kanade.tachiyomi.extension.update

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckNetwork
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckSchedule
import java.util.concurrent.TimeUnit
import kotlin.time.toJavaDuration

private const val BACKOFF_MINUTES = 30L

/** Replaces the queued request, so a changed [schedule] applies at once. */
fun scheduleExtensionUpdateCheck(
    workManager: WorkManager,
    schedule: ExtensionUpdateCheckSchedule = ExtensionUpdateCheckSchedule(),
) {
    val network =
        when (schedule.network) {
            ExtensionUpdateCheckNetwork.Connected -> NetworkType.CONNECTED
            ExtensionUpdateCheckNetwork.Unmetered -> NetworkType.UNMETERED
        }

    val request =
        PeriodicWorkRequestBuilder<ExtensionUpdateWorker>(
            repeatInterval = schedule.minInterval.toJavaDuration(),
            flexTimeInterval = schedule.flex.toJavaDuration(),
        ).setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_MINUTES, TimeUnit.MINUTES)
            .build()

    workManager.enqueueUniquePeriodicWork(ExtensionUpdateWorker.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
}

fun cancelExtensionUpdateCheck(workManager: WorkManager) {
    workManager.cancelUniqueWork(ExtensionUpdateWorker.WORK_NAME)
}
