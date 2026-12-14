package eu.kanade.tachiyomi.extension.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.io.IOException

class ExtensionUpdateWorker(
    context: Context,
    params: WorkerParameters,
    private val checker: ExtensionUpdateChecker,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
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
        const val MAX_RETRIES = 3
    }
}
