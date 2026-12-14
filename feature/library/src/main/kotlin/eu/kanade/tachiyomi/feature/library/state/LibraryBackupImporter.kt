package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.backup.BackupRestoreReport

/** Restores a backup file that the user picked. [uri] is the content URI that the system picker returned. */
fun interface LibraryBackupImporter {
    suspend fun import(uri: String): Result<BackupRestoreReport>
}
