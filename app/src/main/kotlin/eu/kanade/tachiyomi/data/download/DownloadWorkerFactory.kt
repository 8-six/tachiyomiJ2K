package eu.kanade.tachiyomi.data.download

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.preferences.Preferences

@Inject
class DownloadWorkerFactory(
    private val manager: DownloadManager,
    private val networkStatus: DownloadNetworkStatus,
    private val preferences: Preferences,
    private val notifier: DownloadNotifier,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == DownloadWorker::class.java.name) {
            DownloadWorker(
                context = appContext,
                params = workerParameters,
                manager = manager,
                networkStatus = networkStatus,
                preferences = preferences,
                notifier = notifier,
            )
        } else {
            null
        }
}
