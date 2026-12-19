package eu.kanade.tachiyomi.di

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.BackupWorkerFactory
import eu.kanade.tachiyomi.data.download.DownloadWorkerFactory
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateWorkerFactory
import eu.kanade.tachiyomi.data.track.DelayedTrackingUpdateWorkerFactory
import eu.kanade.tachiyomi.data.updater.AppUpdateWorkerFactory
import eu.kanade.tachiyomi.extension.update.ExtensionUpdateWorkerFactory

@Inject
class AppWorkerFactory(
    private val extensionUpdateFactory: ExtensionUpdateWorkerFactory,
    private val downloadFactory: DownloadWorkerFactory,
    private val libraryUpdateFactory: LibraryUpdateWorkerFactory,
    private val trackingUpdateFactory: DelayedTrackingUpdateWorkerFactory,
    private val backupFactory: BackupWorkerFactory,
    private val appUpdateFactory: AppUpdateWorkerFactory,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        extensionUpdateFactory.createWorker(appContext, workerClassName, workerParameters)
            ?: downloadFactory.createWorker(appContext, workerClassName, workerParameters)
            ?: libraryUpdateFactory.createWorker(appContext, workerClassName, workerParameters)
            ?: trackingUpdateFactory.createWorker(appContext, workerClassName, workerParameters)
            ?: backupFactory.createWorker(appContext, workerClassName, workerParameters)
            ?: appUpdateFactory.createWorker(appContext, workerClassName, workerParameters)
}
