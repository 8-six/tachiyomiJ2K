package eu.kanade.tachiyomi.data.download

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.hasPending
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.delay

class DownloadWorker(
    context: Context,
    params: WorkerParameters,
    private val manager: DownloadManager,
    private val networkStatus: DownloadNetworkStatus,
    private val preferences: Preferences,
    private val notifier: DownloadNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        manager.awaitRestored()
        var result: Result = Result.retry()

        try {
            result = runQueue()
        } finally {
            if (result != Result.success()) notifier.dismissProgress()
        }

        return result
    }

    private suspend fun runQueue(): Result {
        var result: Result = Result.retry()
        var isDone = false
        var isLastAllowed: Boolean? = null

        while (!isStopped && !isDone) {
            val isAllowed = isNetworkAllowed()

            if (isAllowed != isLastAllowed) {
                manager.refreshNetworkPolicy()
                isLastAllowed = isAllowed
            }

            if (!isAllowed) {
                isDone = true
            } else {
                val state = manager.state.value

                when {
                    state.isPaused -> {
                        notifier.dismissProgress()
                        result = Result.success()
                        isDone = true
                    }

                    !state.hasPending() -> {
                        notifier.onFinished(state)
                        result = Result.success()
                        isDone = true
                    }

                    else -> {
                        notifier.showProgress(state)
                        delay(POLL_INTERVAL_MS)
                    }
                }
            }
        }

        return result
    }

    private fun isNetworkAllowed(): Boolean = networkStatus.isAllowed(preferences.downloadOnlyOverWifi().get())

    companion object {
        const val POLL_INTERVAL_MS = 200L
    }
}
