package eu.kanade.tachiyomi.data.database

import android.content.Context
import androidx.core.content.edit
import androidx.sqlite.db.SupportSQLiteDatabase
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit

// 8SIX -->

/**
 * Keeps the library safe from a damaged database file.
 *
 * - Once a day a checked copy of the database is kept, three at most ([takeSnapshotIfDue]).
 * - When SQLite reports the file as corrupt, it is moved aside instead of deleted, and the newest
 *   copy takes its place ([recover]). Without a copy, the app starts with an empty database as
 *   before, but the damaged file is kept so it can still be rescued.
 */
object DatabaseSnapshots {
    private const val SNAPSHOT_DIR = "db-snapshots"
    private const val QUARANTINE_DIR = "db-quarantine"
    private const val PREFIX = "tachiyomi-"
    private const val SUFFIX = ".db"
    const val MAX_SNAPSHOTS = 3
    const val MAX_QUARANTINED = 2
    private val SNAPSHOT_INTERVAL = TimeUnit.HOURS.toMillis(24)

    private const val PREFS = "database_recovery"
    private const val KEY_RECOVERED_AT = "recovered_at"
    private const val KEY_SNAPSHOT_TIME = "snapshot_time"

    /** Files of a database: the file itself and SQLite's companions, which belong to it. */
    private fun companions(db: File) = listOf(db, File(db.path + "-wal"), File(db.path + "-shm"), File(db.path + "-journal"))

    fun snapshotDir(context: Context) = File(context.filesDir, SNAPSHOT_DIR)

    private fun quarantineDir(context: Context) = File(context.filesDir, QUARANTINE_DIR)

    /** Snapshots, newest first. Their names carry their time, so no file dates are trusted. */
    fun snapshots(context: Context): List<File> = snapshotsIn(snapshotDir(context))

    fun snapshotsIn(dir: File): List<File> =
        dir
            .listFiles { file -> file.name.startsWith(PREFIX) && file.name.endsWith(SUFFIX) }
            .orEmpty()
            .sortedByDescending { timeOf(it) }

    fun timeOf(file: File): Long =
        file.name
            .removePrefix(PREFIX)
            .removeSuffix(SUFFIX)
            .toLongOrNull() ?: 0L

    /** Whether SQLite finds the database whole. quick_check skips the slow index comparison. */
    fun isHealthy(db: SupportSQLiteDatabase): Boolean =
        runCatching {
            db.query("PRAGMA quick_check").use { cursor -> cursor.moveToFirst() && cursor.getString(0) == "ok" }
        }.getOrElse {
            Timber.e(it, "Database check failed")
            false
        }

    /**
     * Writes a consistent copy of the open database to [target] with VACUUM INTO, which reads in a
     * snapshot of its own, so the app keeps writing meanwhile. The bundled SQLite supports it on
     * every Android version.
     */
    fun copyTo(
        db: SupportSQLiteDatabase,
        target: File,
    ) {
        target.delete()
        target.parentFile?.mkdirs()
        db.execSQL("VACUUM INTO '${target.absolutePath.replace("'", "''")}'")
    }

    /**
     * Keeps today's copy if the last one is a day old. A damaged database is never copied, so the
     * good copies aren't pushed out by bad ones.
     *
     * @return the new snapshot, or null if none was due or the database is damaged.
     */
    fun takeSnapshotIfDue(
        context: Context,
        db: SupportSQLiteDatabase,
        now: Long = System.currentTimeMillis(),
    ): File? {
        val latest = snapshots(context).firstOrNull()
        if (latest != null && now - timeOf(latest) < SNAPSHOT_INTERVAL && now >= timeOf(latest)) return null
        if (!isHealthy(db)) return null
        val dir = snapshotDir(context)
        val temp = File(dir, "partial$SUFFIX.tmp")
        return try {
            copyTo(db, temp)
            val snapshot = File(dir, "$PREFIX$now$SUFFIX")
            if (!temp.renameTo(snapshot)) return null
            snapshots(context).drop(MAX_SNAPSHOTS).forEach { it.delete() }
            snapshot
        } catch (e: Exception) {
            Timber.e(e, "Could not keep a database snapshot")
            temp.delete()
            null
        }
    }

    /**
     * Called when SQLite finds [dbFile] corrupt, before it would delete it: moves it aside and puts
     * the newest snapshot in its place. The caller has closed the database.
     *
     * @return whether a snapshot was put in place.
     */
    fun recover(
        context: Context,
        dbFile: File,
        now: Long = System.currentTimeMillis(),
    ): Boolean {
        val snapshot = recoverFiles(snapshotDir(context), quarantineDir(context), dbFile, now) ?: return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit(commit = true) {
            putLong(KEY_RECOVERED_AT, now)
            putLong(KEY_SNAPSHOT_TIME, timeOf(snapshot))
        }
        return true
    }

    /**
     * The file work of [recover], apart from Android so it can be tested.
     *
     * @return the snapshot now in place of [dbFile], or null if there was none (or it failed).
     */
    fun recoverFiles(
        snapshotDir: File,
        quarantineDir: File,
        dbFile: File,
        now: Long,
    ): File? {
        quarantine(quarantineDir, dbFile, now)
        val snapshot = snapshotsIn(snapshotDir).firstOrNull() ?: return null
        return try {
            snapshot.copyTo(dbFile, overwrite = true)
            snapshot
        } catch (e: Exception) {
            Timber.e(e, "Could not restore the database snapshot")
            dbFile.delete()
            null
        }
    }

    private fun quarantine(
        dir: File,
        dbFile: File,
        now: Long,
    ) {
        dir.mkdirs()
        companions(dbFile).filter { it.exists() }.forEach { file ->
            val target = File(dir, "$now-${file.name}")
            if (!file.renameTo(target)) {
                runCatching { file.copyTo(target, overwrite = true) }
                file.delete()
            }
        }
        // Keep the newest few damaged databases (each with its companion files)
        dir
            .listFiles()
            .orEmpty()
            .groupBy { it.name.substringBefore('-').toLongOrNull() ?: 0L }
            .toSortedMap(compareByDescending { it })
            .values
            .drop(MAX_QUARANTINED)
            .flatten()
            .forEach { it.delete() }
    }

    /**
     * The time of the snapshot the database was restored from, once: the notice is shown a
     * single time. Null if nothing was restored since the last call.
     */
    fun consumeRecoveryNotice(context: Context): Long? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_RECOVERED_AT)) return null
        val time = prefs.getLong(KEY_SNAPSHOT_TIME, 0L)
        prefs.edit { clear() }
        return time
    }
}
// 8SIX <--
