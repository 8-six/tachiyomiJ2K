package eu.kanade.tachiyomi.extension.update

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import java.io.File

/** Set it on the WorkManager configuration. The worker needs the graph, which the default factory cannot give. */
@Inject
class ExtensionUpdateWorkerFactory(
    private val source: ExtensionUpdateSource,
    private val settings: ExtensionUpdateSettings,
    private val autoInstaller: ExtensionAutoInstaller,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == ExtensionUpdateWorker::class.java.name) {
            ExtensionUpdateWorker(
                context = appContext,
                params = workerParameters,
                checker = checkerFor(appContext),
                settings = settings,
            )
        } else {
            null
        }

    // The notified set is device state: it must not come back from a restore, or the user would miss updates.
    private fun checkerFor(context: Context) =
        ExtensionUpdateChecker(
            source = source,
            store = FileNotifiedUpdatesStore(File(context.noBackupFilesDir, STORE_FILE_NAME)),
            notifier = AndroidExtensionUpdateNotifier(context),
            autoInstaller = autoInstaller,
        )

    private companion object {
        const val STORE_FILE_NAME = "extension_update_notified.txt"
    }
}
