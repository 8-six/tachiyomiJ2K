package eu.kanade.tachiyomi.data.backup

import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.core.backup.BackupConst
import java.io.IOException

/**
 * J2K's automatic backup: before the new file, it keeps the newest `slots - 1` backups of the folder (names sort by
 * date) and removes the rest. Files that are not backups, and manual backups outside the folder, stay untouched.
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
            folder
                .names()
                .asSequence()
                .filter { name -> Backup.filenameRegex.matches(name) }
                .sortedDescending()
                .drop((slots - 1).coerceAtLeast(0))
                .forEach(folder::delete)

            // The writer closes the stream: LibraryBackup.write wraps it in use.
            @Suppress("MissingUseCall")
            val output = folder.create(fileName)

            writer.write(output = output, flags = BackupConst.BACKUP_ALL).onFailure {
                // A half-written file would count as the newest backup and push a good one out next time.
                folder.delete(fileName)
            }
        } catch (error: IOException) {
            Result.failure(error)
        } catch (error: SecurityException) {
            Result.failure(IOException("No permission to write to the backup folder", error))
        }
}
