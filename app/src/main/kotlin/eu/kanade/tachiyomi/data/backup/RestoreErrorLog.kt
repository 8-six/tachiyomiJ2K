package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.backup.BackupIgnoredItem
import java.io.File
import java.io.IOException

/** J2K's `tachiyomi_restore.txt`: what a restore skipped and why, one item per line, for the "Open log" action. */
@Inject
class RestoreErrorLog(
    private val application: Application,
) {
    /** Writes [ignored] and returns the address other apps can read it from, or null when nothing was written. */
    fun write(ignored: List<BackupIgnoredItem>): Uri? {
        if (ignored.isEmpty()) return null

        return try {
            // The logs folder is the one the app's FileProvider shares.
            val folder = File(application.cacheDir, LOG_FOLDER).apply { mkdirs() }
            val file = File(folder, LOG_FILE)

            file.bufferedWriter().use { writer ->
                ignored.forEach { item -> writer.appendLine("${item.location}: ${item.reason}") }
            }

            FileProvider.getUriForFile(application, "${application.packageName}.$PROVIDER_SUFFIX", file)
        } catch (error: IOException) {
            Log.w(TAG, "Cannot write the restore log", error)
            null
        }
    }

    internal companion object {
        const val LOG_FILE = "tachiyomi_restore.txt"
        const val LOG_FOLDER = "logs"
        private const val PROVIDER_SUFFIX = "files"
        private const val TAG = "RestoreErrorLog"
    }
}
