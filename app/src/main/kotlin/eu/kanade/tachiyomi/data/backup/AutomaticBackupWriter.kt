package eu.kanade.tachiyomi.data.backup

import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.core.backup.BackupConst
import java.io.IOException

/**
 * J2K's automatic backup: writes the new file, then keeps the newest `slots - 1` of the others in the folder (names
 * sort by date) and removes the rest. Files that are not backups, and manual backups outside the folder, stay
 * untouched. A backup that fails or is stopped leaves the folder as it was.
 */
class AutomaticBackupWriter(
    private val writer: BackupStreamWriter,
) {
    @Suppress("TooGenericExceptionCaught") // Boundary: a provider failure becomes Result.failure, like the writer's.
    suspend fun run(
        folder: BackupFolder,
        slots: Int,
        fileName: String = Backup.getBackupFilename(),
    ): Result<Unit> =
        try {
            write(folder = folder, fileName = fileName).onSuccess {
                prune(folder = folder, kept = (slots - 1).coerceAtLeast(0), newest = fileName)
            }
        } catch (error: IOException) {
            Result.failure(error)
        } catch (error: SecurityException) {
            Result.failure(IOException("No permission to write to the backup folder", error))
        }

    private suspend fun write(
        folder: BackupFolder,
        fileName: String,
    ): Result<Unit> {
        // The writer closes the stream: LibraryBackup.write wraps it in use.
        @Suppress("MissingUseCall")
        val output = folder.create(fileName)
        var isWritten = false

        return try {
            writer.write(output = output, flags = BackupConst.BACKUP_ALL).also { result ->
                isWritten = result.isSuccess
            }
        } finally {
            // Also when the system stops the work: an empty file would count as a backup and push a good one out.
            if (!isWritten) folder.delete(fileName)
        }
    }

    private fun prune(
        folder: BackupFolder,
        kept: Int,
        newest: String,
    ) {
        folder
            .names()
            .asSequence()
            .filter { name -> name != newest && Backup.filenameRegex.matches(name) }
            .sortedDescending()
            .drop(kept)
            .forEach(folder::delete)
    }
}
