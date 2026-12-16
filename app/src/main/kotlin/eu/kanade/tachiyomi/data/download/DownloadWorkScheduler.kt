package eu.kanade.tachiyomi.data.download

import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import eu.kanade.tachiyomi.core.preferences.Preferences
import java.util.concurrent.TimeUnit

open class DownloadWorkScheduler(
    private val workManager: WorkManager,
    private val preferences: Preferences,
) {
    open fun enqueue() {
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, buildRequest())
    }

    open fun replace() {
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, buildRequest())
    }

    open fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    internal fun buildRequest(): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<DownloadWorker>()
            .addTag(TAG)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(requiredNetwork()).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()

    private fun requiredNetwork(): NetworkType =
        if (preferences.downloadOnlyOverWifi().get()) NetworkType.UNMETERED else NetworkType.CONNECTED

    companion object {
        const val WORK_NAME = "download_queue"
        const val TAG = "downloads"
        const val BACKOFF_SECONDS = 30L
    }
}
