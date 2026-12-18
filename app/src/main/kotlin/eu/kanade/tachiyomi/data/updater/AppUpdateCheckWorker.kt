package eu.kanade.tachiyomi.data.updater

import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.updater.AppUpdateResult
import java.io.IOException

/** J2K's `AppUpdateJob`: checks when due, notifies, and queues the idle auto-update the user allows. */
class AppUpdateCheckWorker(
    context: Context,
    params: WorkerParameters,
    private val check: AppUpdateCheck,
    private val scheduler: AppUpdateScheduler,
    private val preferences: Preferences,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        try {
            val result = check.run(isUserPrompt = false)

            if (result is AppUpdateResult.NewUpdate) onNewUpdate(result)
            Result.success()
        } catch (_: IOException) {
            // GitHub can't be read now; the next period checks again.
            Result.failure()
        }

    private fun onNewUpdate(update: AppUpdateResult.NewUpdate) {
        val network = AppUpdatePolicy.idleDownloadNetwork(preferences.appShouldAutoUpdate().get())

        // Before Android 12 every install asks the user, so a download nobody watches would only wait.
        if (network != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) scheduler.startIdleDownload(network)
        AppUpdateNotifier(applicationContext).promptUpdate(update)
    }
}
