package eu.kanade.tachiyomi.extension.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import java.io.IOException

class ExtensionUpdateWorker(
    context: Context,
    params: WorkerParameters,
    private val checker: ExtensionUpdateChecker,
    private val settings: ExtensionUpdateSettings,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        if (!settings.isUpdateCheckEnabled) {
            Result.success()
        } else {
            runCheck()
        }

    private suspend fun runCheck(): Result =
        try {
            when (checker.run()) {
                ExtensionUpdateRunResult.Done -> {
                    Result.success()
                }

                ExtensionUpdateRunResult.Retry -> {
                    if (runAttemptCount <
                        MAX_RETRIES
                    ) {
                        Result.retry()
                    } else {
                        Result.success()
                    }
                }
            }
        } catch (_: IOException) {
            // The store could not be written. The next period checks again.
            Result.failure()
        }

    companion object {
        const val WORK_NAME = "extension_update_check"
        const val UNMETERED_WORK_NAME = "extension_update_check_unmetered"
        const val MAX_RETRIES = 3
    }
}
