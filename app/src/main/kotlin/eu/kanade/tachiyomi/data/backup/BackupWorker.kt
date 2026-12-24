package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.kanade.tachiyomi.core.preferences.Preferences
import java.io.File

/** J2K's periodic backup job: one automatic backup into `<backup location>/automatic/`. */
class BackupWorker(
    context: Context,
    params: WorkerParameters,
    private val preferences: Preferences,
    private val writer: AutomaticBackupWriter,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val folder =
            automaticBackupFolder(
                application = applicationContext as Application,
                stored = preferences.backupsDirectory().get(),
                fallback =
                    applicationContext.getExternalFilesDir(BACKUP_FOLDER)
                        ?: File(applicationContext.filesDir, BACKUP_FOLDER),
            )

        return writer.run(folder = folder, slots = preferences.numberOfBackups().get()).fold(
            onSuccess = { Result.success() },
            onFailure = { error ->
                // The next period tries again; the cause stays out of the log, it may name the user's folder.
                Log.w(TAG, "Automatic backup failed: ${error.javaClass.simpleName}")
                Result.failure()
            },
        )
    }

    private companion object {
        const val TAG = "BackupWorker"
        const val BACKUP_FOLDER = "backup"
    }
}
