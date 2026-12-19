package eu.kanade.tachiyomi.data.backup

import java.io.OutputStream

/** Writes a gzipped `.tachibk` with `BackupConst.BACKUP_*` flags; `LibraryBackup.write` in the app. */
fun interface BackupStreamWriter {
    suspend fun write(
        output: OutputStream,
        flags: Int,
    ): Result<Unit>
}
