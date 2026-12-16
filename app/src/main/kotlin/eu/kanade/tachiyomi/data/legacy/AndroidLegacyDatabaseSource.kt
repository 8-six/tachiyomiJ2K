package eu.kanade.tachiyomi.data.legacy

import android.database.sqlite.SQLiteDatabase
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseException
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseReader
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseSource
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import java.io.File
import java.io.IOException
import java.nio.file.Files

@Suppress("TooGenericExceptionCaught") // Android SQLite open failures surface as runtime wrappers mapped below.
class AndroidLegacyDatabaseSource internal constructor(
    private val databaseFile: File,
    private val cacheDirectory: File,
) : LegacyDatabaseSource {
    constructor(databaseFile: File) : this(
        databaseFile = databaseFile,
        cacheDirectory = File(System.getProperty("java.io.tmpdir") ?: ".", "tachi-legacy-import"),
    )

    @Suppress("MissingUseCall") // The caller closes the returned reader through LegacyDatabaseImport.useReader.
    override fun openReadOnly(): LegacyDatabaseReader? =
        if (!databaseFile.exists()) {
            null
        } else {
            openSnapshot()
        }

    private fun openSnapshot(): LegacyDatabaseReader {
        val tempRoot = createTempRootOrThrow()

        try {
            probeOriginalLock()
            val snapshot = copySnapshot(tempRoot = tempRoot)
            val database = SQLiteDatabase.openDatabase(snapshot.path, null, SQLiteDatabase.OPEN_READONLY)

            return AndroidLegacyDatabaseReader(database = database, tempDirectory = tempRoot)
        } catch (error: Exception) {
            tempRoot.deleteRecursively()

            throw mapOpenFailure(error)
        }
    }

    private fun mapOpenFailure(error: Exception): LegacyDatabaseException =
        when (error) {
            is LegacyDatabaseException -> {
                error
            }

            is IOException -> {
                LegacyDatabaseException(
                    LegacyImportError.Io(error.message ?: "Could not copy tachiyomi.db"),
                    error,
                )
            }

            else -> {
                mapLegacySqliteException(error)
            }
        }

    private fun createTempRootOrThrow(): File =
        try {
            createTempRoot()
        } catch (error: IOException) {
            throw LegacyDatabaseException(
                LegacyImportError.Io(error.message ?: "Could not create temporary legacy snapshot"),
                error,
            )
        }

    private fun createTempRoot(): File {
        if (!cacheDirectory.exists() && !cacheDirectory.mkdirs()) {
            throw IOException("Could not create temporary directory ${cacheDirectory.path}")
        }

        return Files.createTempDirectory(cacheDirectory.toPath(), "legacy-import-").toFile()
    }

    private fun probeOriginalLock() {
        // WAL databases are snapshotted together with -wal; opening the original can create -shm/-wal.
        if (File("${databaseFile.path}-wal").exists()) return
        if (isWalModeHeader()) return

        val database = SQLiteDatabase.openDatabase(databaseFile.path, null, SQLiteDatabase.OPEN_READONLY)

        try {
            database.rawQuery("SELECT COUNT(*) FROM sqlite_master", null).use { cursor ->
                if (!cursor.moveToFirst()) {
                    throw LegacyDatabaseException(LegacyImportError.Corrupt)
                }
            }
        } finally {
            database.close()
        }
    }

    private fun isWalModeHeader(): Boolean {
        val header = ByteArray(SQLITE_HEADER_SIZE)
        val bytesRead = databaseFile.inputStream().use { stream -> stream.read(header) }

        if (bytesRead < SQLITE_HEADER_SIZE) return false

        return header[WAL_WRITE_VERSION_OFFSET].toInt() == WAL_FORMAT_VERSION &&
            header[WAL_READ_VERSION_OFFSET].toInt() == WAL_FORMAT_VERSION
    }

    private fun copySnapshot(tempRoot: File): File {
        val snapshotDirectory = File(tempRoot, "snapshot")

        if (!snapshotDirectory.mkdirs()) {
            throw IOException("Could not create temporary snapshot directory")
        }

        val snapshot = File(snapshotDirectory, databaseFile.name)

        databaseFile.copyTo(target = snapshot, overwrite = true)
        copyWal(sourceMain = databaseFile, targetMain = snapshot)

        return snapshot
    }

    private fun copyWal(
        sourceMain: File,
        targetMain: File,
    ) {
        val sourceWal = File("${sourceMain.path}-wal")

        if (sourceWal.exists()) {
            sourceWal.copyTo(target = File("${targetMain.path}-wal"), overwrite = true)
        }
    }

    private companion object {
        const val SQLITE_HEADER_SIZE = 20
        const val WAL_WRITE_VERSION_OFFSET = 18
        const val WAL_READ_VERSION_OFFSET = 19
        const val WAL_FORMAT_VERSION = 2
    }
}
