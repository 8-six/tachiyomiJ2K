package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Writes a copy of the open library database for rescue or inspection, as J2K's Export database did.
 *
 * [databaseFile] is the file behind [database]; [workDirectory] holds the copy while it is made; [openCopy] opens
 * a copy with the platform's SQLite. VACUUM INTO would be simpler, but Android 10's SQLite (3.22) lacks it.
 */
class DatabaseExport(
    private val database: TachiDatabase,
    private val databaseFile: File,
    private val workDirectory: File,
    private val openCopy: (File) -> SqlDriver,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /** Writes the copy to [output] and closes it. A failure carries the error, and leaves no copy behind. */
    @Suppress("TooGenericExceptionCaught") // SQLite throws android.database or java.sql errors, by platform.
    suspend fun export(output: OutputStream): Result<Unit> =
        withContext(ioDispatcher) {
            val copy = File(workDirectory, COPY_NAME)

            try {
                output.use { stream ->
                    copyFiles(copy)
                    clean(copy)
                    copy.inputStream().use { input -> input.copyTo(stream) }
                }

                Result.success(Unit)
            } catch (error: Exception) {
                Result.failure(error)
            } finally {
                companions(copy).forEach(File::delete)
            }
        }

    // The open write transaction stops every writer, and so every checkpoint, while the file and its WAL are read.
    private fun copyFiles(copy: File) {
        workDirectory.mkdirs()
        companions(copy).forEach(File::delete)

        database.transaction {
            databaseFile.copyTo(copy)

            val wal = File(databaseFile.path + WAL_SUFFIX)

            if (wal.length() > 0) wal.copyTo(File(copy.path + WAL_SUFFIX))
        }
    }

    // Opening the copy replays its WAL; DELETE journaling folds it into one file other tools can open.
    // Novel plugin storage may hold session tokens, and VACUUM drops the freed pages that still hold them.
    private fun clean(copy: File) {
        openCopy(copy).use { driver ->
            driver.executeQuery(
                identifier = null,
                sql = "PRAGMA journal_mode = DELETE",
                mapper = { cursor -> QueryResult.Value(cursor.next().value) },
                parameters = 0,
            )
            driver.execute(identifier = null, sql = "DELETE FROM novel_plugin_storage", parameters = 0)
            driver.execute(identifier = null, sql = "VACUUM", parameters = 0)
        }
    }

    private fun companions(file: File): List<File> =
        listOf(file, File(file.path + WAL_SUFFIX), File(file.path + "-shm"), File(file.path + "-journal"))

    companion object {
        private const val COPY_NAME = "database-export.db"
        private const val WAL_SUFFIX = "-wal"

        /** J2K's name for the exported file, such as `tachiyomi_2026-12-18_10-30.db`. */
        fun fileName(date: Date = Date()): String =
            "tachiyomi_${SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(date)}.db"
    }
}
