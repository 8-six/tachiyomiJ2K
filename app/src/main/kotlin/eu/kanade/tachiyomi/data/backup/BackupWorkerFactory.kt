package eu.kanade.tachiyomi.data.backup

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.core.preferences.Preferences

@Inject
class BackupWorkerFactory(
    private val preferences: Preferences,
    // Lazy, so building the other workers never opens the library database.
    private val backup: Lazy<LibraryBackup>,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? =
        if (workerClassName == BackupWorker::class.java.name) {
            BackupWorker(
                context = appContext,
                params = workerParameters,
                preferences = preferences,
                writer = AutomaticBackupWriter { output, flags -> backup.value.write(output, flags) },
            )
        } else {
            null
        }
}
