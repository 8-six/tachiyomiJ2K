package eu.kanade.tachiyomi.data.updater

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.updater.AppUpdateDownloader

@Inject
class AppUpdateWorkerFactory(
    private val check: AppUpdateCheck,
    private val downloader: Lazy<AppUpdateDownloader>,
    // Lazy, so building the other workers never builds the installer.
    private val scheduler: Lazy<AppUpdateScheduler>,
    private val preferences: Preferences,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        when (workerClassName) {
            AppUpdateCheckWorker::class.java.name -> {
                AppUpdateCheckWorker(
                    context = appContext,
                    params = workerParameters,
                    check = check,
                    scheduler = scheduler.value,
                    preferences = preferences,
                )
            }

            AppUpdateDownloadWorker::class.java.name -> {
                AppUpdateDownloadWorker(
                    context = appContext,
                    params = workerParameters,
                    check = check,
                    downloader = downloader.value,
                    scheduler = scheduler.value,
                    preferences = preferences,
                )
            }

            else -> {
                null
            }
        }
}
