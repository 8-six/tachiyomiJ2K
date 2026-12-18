package eu.kanade.tachiyomi.extension.update

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckNetwork
import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckSchedule
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import java.util.concurrent.TimeUnit
import kotlin.time.toJavaDuration

private const val BACKOFF_MINUTES = 30L

/** Replaces the queued request, so a changed [schedule] applies at once. Cancels it when the user turned checks off. */
fun scheduleExtensionUpdateCheck(
    workManager: WorkManager,
    settings: ExtensionUpdateSettings,
    schedule: ExtensionUpdateCheckSchedule = ExtensionUpdateCheckSchedule(),
) {
    if (!settings.isUpdateCheckEnabled) {
        cancelExtensionUpdateCheck(workManager)

        return
    }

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
    workManager.cancelUniqueWork(ExtensionUpdateWorker.UNMETERED_WORK_NAME)
}

/** J2K's runJobAgain: one more check once the connection is unmetered, so Wi-Fi-only updates install then. */
fun scheduleUnmeteredUpdateCheck(workManager: WorkManager) {
    val request =
        OneTimeWorkRequestBuilder<ExtensionUpdateWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build())
            .build()

    workManager.enqueueUniqueWork(ExtensionUpdateWorker.UNMETERED_WORK_NAME, ExistingWorkPolicy.KEEP, request)
}
