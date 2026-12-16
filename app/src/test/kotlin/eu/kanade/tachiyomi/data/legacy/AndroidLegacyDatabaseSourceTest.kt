package eu.kanade.tachiyomi.data.legacy

import android.app.Application
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseException
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseImport
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportCheck
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportLimitation
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class AndroidLegacyDatabaseSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `reads v29 through the Android adapter and imports with legacy file unchanged`() =
        runTest {
            val legacyDirectory = folder.newFolder("v29-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")

            createV29Database(legacyFile)
            val bytesBefore = legacyFile.readBytes()
            val hashBefore = sha256(legacyFile)
            val before = snapshotDirectory(legacyDirectory)
            val source = AndroidLegacyDatabaseSource(legacyFile)
            val dispatcher = StandardTestDispatcher(testScheduler)

            assertAndroidV29Reader(source)
            assertAndroidV29Import(source = source, dispatcher = dispatcher)
            assertEquals(bytesBefore.toList(), legacyFile.readBytes().toList())
            assertEquals(hashBefore, sha256(legacyFile))
            assertEquals(before, snapshotDirectory(legacyDirectory))
        }

    @Test
    fun `rollback legacy database without wal opens and leaves directory unchanged`() =
        runTest {
            val legacyDirectory = folder.newFolder("rollback-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")
            val cacheDirectory = folder.newFolder("rollback-cache")

            createV29Database(legacyFile)
            assertTrue(!File("${legacyFile.path}-wal").exists())
            val before = snapshotDirectory(legacyDirectory)
            val source = AndroidLegacyDatabaseSource(legacyFile, cacheDirectory)

            assertAndroidV29Reader(source)
            assertEquals(before, snapshotDirectory(legacyDirectory))
            assertTrue(cacheDirectory.list().orEmpty().isEmpty())
        }

    @Test
    fun `wal mode legacy database without wal leaves directory unchanged`() =
        runTest {
            val legacyDirectory = folder.newFolder("wal-no-wal-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")
            val cacheDirectory = folder.newFolder("wal-no-wal-cache")

            createV29Database(legacyFile)
            val writer = SQLiteDatabase.openDatabase(legacyFile.path, null, SQLiteDatabase.OPEN_READWRITE)

            try {
                writer.rawQuery("PRAGMA journal_mode=WAL", null).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("wal", cursor.getString(0))
                }

                writer.execSQL("UPDATE mangas SET title = 'Legacy WAL' WHERE _id = 1")
                writer.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { cursor -> cursor.moveToFirst() }
            } finally {
                writer.close()
            }

            assertTrue(!File("${legacyFile.path}-wal").exists())
            assertTrue(!File("${legacyFile.path}-shm").exists())
            val before = snapshotDirectory(legacyDirectory)
            val source = AndroidLegacyDatabaseSource(legacyFile, cacheDirectory)
            val dispatcher = StandardTestDispatcher(testScheduler)

            assertAndroidV29Import(
                source = source,
                dispatcher = dispatcher,
                expectedTitle = "Legacy WAL",
            )
            assertEquals(before, snapshotDirectory(legacyDirectory))
            assertTrue(cacheDirectory.list().orEmpty().isEmpty())
        }

    @Test
    fun `wal legacy database keeps wal transactions and leaves legacy directory unchanged`() =
        runTest {
            val legacyDirectory = folder.newFolder("wal-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")
            val cacheDirectory = folder.newFolder("wal-cache")

            withWalV29Database(legacyFile) {
                assertTrue(File("${legacyFile.path}-wal").exists())
                val before = snapshotDirectory(legacyDirectory)
                val source = AndroidLegacyDatabaseSource(legacyFile, cacheDirectory)
                val dispatcher = StandardTestDispatcher(testScheduler)

                assertAndroidV29Import(
                    source = source,
                    dispatcher = dispatcher,
                    expectedTitle = "Legacy WAL",
                    onChecked = {
                        assertEquals(before, snapshotDirectory(legacyDirectory))
                    },
                )
                assertEquals(before, snapshotDirectory(legacyDirectory))
                assertTrue(cacheDirectory.list().orEmpty().isEmpty())
            }
        }

    private fun assertAndroidV29Reader(source: AndroidLegacyDatabaseSource) {
        source.openReadOnly()?.use { database ->
            assertEquals(29, database.userVersion())
            assertTrue(database.tables().contains("mangas"))
            assertEquals(
                listOf(
                    "_id",
                    "name",
                    "sort",
                    "flags",
                    "manga_order",
                    "parent_id",
                    "tracker_status",
                    "update_interval",
                    "update_last_run",
                    "date_added",
                    "date_modified",
                ),
                database.columns("categories"),
            )
            assertEquals(1, database.query("SELECT * FROM mangas").size)
            assertEquals(1, database.query("SELECT * FROM categories").size)
        } ?: error("tachiyomi.db should open")
    }

    private suspend fun assertAndroidV29Import(
        source: AndroidLegacyDatabaseSource,
        dispatcher: TestDispatcher,
        expectedTitle: String = "Legacy",
        onChecked: () -> Unit = {},
    ) {
        val application = RuntimeEnvironment.getApplication() as Application

        AndroidSqliteDriver(TachiDatabase.Schema, application, null).use { targetDriver ->
            val database = TachiDatabase(targetDriver)
            val library = LibraryRepository(database, dispatcher)
            val importer =
                LegacyDatabaseImport(
                    source = source,
                    library = library,
                    ioDispatcher = dispatcher,
                )

            assertEquals(
                LegacyImportCheck.Available(version = 29, works = 1, categories = 1),
                importer.check(),
            )
            onChecked()
            val result = importer.importLibrary() as LegacyImportResult.Imported
            val report = result.report
            val key = WorkKey(sourceId = 1L, path = "/manga/1")
            val snapshot = library.fullSnapshot()
            val work = snapshot.works.single()

            assertEquals(29, report.version)
            assertEquals(1, report.works)
            assertEquals(1, report.categories)
            assertEquals(1, report.chapters)
            assertEquals(1, report.history)
            assertEquals(1, report.tracks)
            assertEquals(0, report.highlights)
            assertEquals(0, report.mergedMembers)
            assertEquals(0, report.searchMetadata)
            assertEquals(0, report.omittedPluginStorageEntries)
            assertEquals(listOf(LegacyImportLimitation.CUSTOM_INFO_AND_COVERS), report.limitations)
            assertEquals(key, work.work.key)
            assertEquals(MediaKind.MANGA, work.work.kind)
            assertEquals(expectedTitle, work.work.title)
            assertEquals(listOf("Action", "Drama"), work.metadata.genres)
            assertEquals("Author", work.metadata.author)
            assertEquals(1.5, checkNotNull(work.chapterDetails.single().chapterNumber), 0.0)
            assertEquals(ReadingPosition.Page(12L), work.chapters.single().position)
            assertEquals(0L, work.tracking.single().libraryId)
            assertEquals(8.0f, work.tracking.single().score, 0.0f)
            assertEquals("Track", work.tracking.single().title)
        }
    }

    @Test
    @Suppress("MissingUseCall") // A missing file returns null and opens no Closeable.
    fun `missing legacy file returns null reader`() {
        val missing = folder.newFile("tachiyomi.db").apply { delete() }

        assertNull(AndroidLegacyDatabaseSource(missing).openReadOnly())
    }

    @Test
    fun `blob value maps to invalid data error without changing target`() =
        runTest {
            val legacyFile = folder.newFile("tachiyomi.db")

            createV29Database(legacyFile) { database ->
                database.execSQL("DELETE FROM mangas")
                val values =
                    ContentValues().apply {
                        put("_id", 1L)
                        put("source", 1L)
                        put("url", "/manga/blob")
                        put("title", byteArrayOf(1, 2, 3))
                    }

                database.insertOrThrow("mangas", null, values)
            }

            val application = RuntimeEnvironment.getApplication() as Application
            val dispatcher = StandardTestDispatcher(testScheduler)

            AndroidSqliteDriver(TachiDatabase.Schema, application, null).use { targetDriver ->
                val library = LibraryRepository(TachiDatabase(targetDriver), dispatcher)
                val importer =
                    LegacyDatabaseImport(
                        source = AndroidLegacyDatabaseSource(legacyFile),
                        library = library,
                        ioDispatcher = dispatcher,
                    )
                val before = library.fullSnapshot()
                val result = importer.importLibrary()

                assertEquals(
                    LegacyImportResult.Failed(LegacyImportError.InvalidData("mangas.title must be text")),
                    result,
                )
                assertEquals(before, library.fullSnapshot())
            }
        }

    @Test
    fun `locked legacy database returns Locked through Android adapter without changing directory`() =
        runTest {
            val legacyDirectory = folder.newFolder("locked-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")
            val cacheDirectory = folder.newFolder("locked-cache")

            createV29Database(legacyFile)
            val writer = SQLiteDatabase.openDatabase(legacyFile.path, null, SQLiteDatabase.OPEN_READWRITE)

            try {
                writer.execSQL("BEGIN EXCLUSIVE")
                val before = snapshotDirectory(legacyDirectory)
                val source = AndroidLegacyDatabaseSource(legacyFile, cacheDirectory)

                assertAndroidTypedFailure(
                    source = source,
                    dispatcher = StandardTestDispatcher(testScheduler),
                    expectedCheck = LegacyImportCheck.Failed(LegacyImportError.Locked),
                    expectedImport = LegacyImportError.Locked,
                )
                assertEquals(before, snapshotDirectory(legacyDirectory))
                assertTrue(cacheDirectory.list().orEmpty().isEmpty())
            } finally {
                writer.close()
            }
        }

    @Test
    fun `corrupt legacy file returns Corrupt through Android adapter without changing directory`() =
        runTest {
            val legacyDirectory = folder.newFolder("corrupt-legacy")
            val legacyFile = File(legacyDirectory, "tachiyomi.db")
            val cacheDirectory = folder.newFolder("corrupt-cache")

            legacyFile.writeBytes("not a sqlite database".toByteArray())
            val before = snapshotDirectory(legacyDirectory)
            val source = AndroidLegacyDatabaseSource(legacyFile, cacheDirectory)

            assertAndroidTypedFailure(
                source = source,
                dispatcher = StandardTestDispatcher(testScheduler),
                expectedCheck = LegacyImportCheck.Failed(LegacyImportError.Corrupt),
                expectedImport = LegacyImportError.Corrupt,
            )
            assertEquals(before, snapshotDirectory(legacyDirectory))
            assertTrue(cacheDirectory.list().orEmpty().isEmpty())
        }

    private suspend fun assertAndroidTypedFailure(
        source: AndroidLegacyDatabaseSource,
        dispatcher: TestDispatcher,
        expectedCheck: LegacyImportCheck,
        expectedImport: LegacyImportError,
    ) {
        val application = RuntimeEnvironment.getApplication() as Application

        AndroidSqliteDriver(TachiDatabase.Schema, application, null).use { targetDriver ->
            val library = LibraryRepository(TachiDatabase(targetDriver), dispatcher)
            val before = library.fullSnapshot()
            val importer =
                LegacyDatabaseImport(
                    source = source,
                    library = library,
                    ioDispatcher = dispatcher,
                )

            assertEquals(expectedCheck, importer.check())
            assertEquals(LegacyImportResult.Failed(expectedImport), importer.importLibrary())
            assertEquals(before, library.fullSnapshot())
        }
    }

    @Test
    fun `SQLite exception mapping returns typed errors`() {
        assertEquals(
            LegacyImportError.Locked,
            mapLegacySqliteException(SQLiteDatabaseLockedException("database is locked")).error,
        )
        assertEquals(
            LegacyImportError.Locked,
            mapLegacySqliteException(SQLiteException("database is locked")).error,
        )
        assertEquals(
            LegacyImportError.Corrupt,
            mapLegacySqliteException(SQLiteDatabaseCorruptException("malformed")).error,
        )
        assertEquals(
            LegacyImportError.Corrupt,
            mapLegacySqliteException(SQLiteException("file is not a database")).error,
        )
        assertEquals(
            LegacyImportError.MissingSchema(listOf("chapters")),
            mapLegacySqliteException(SQLiteException("no such table: chapters")).error,
        )
        assertEquals(
            LegacyImportError.MissingSchema(listOf("mangas.memo")),
            mapLegacySqliteException(SQLiteException("no such column: mangas.memo")).error,
        )
        assertTrue(
            mapLegacySqliteException(SQLiteException("unable to write")).error is LegacyImportError.Io,
        )
        val original = LegacyDatabaseException(LegacyImportError.Corrupt)

        assertEquals(original, mapLegacySqliteException(original))
    }

    private fun createV29Database(
        file: File,
        change: (SQLiteDatabase) -> Unit = {},
    ) {
        val database = SQLiteDatabase.openOrCreateDatabase(file, null)

        try {
            for (ddl in V29_SCHEMA) {
                database.execSQL(ddl)
            }

            database.execSQL("PRAGMA user_version = 29")
            database.execSQL(
                "INSERT INTO mangas VALUES (" +
                    "1, 1, '/manga/1', 'Artist', 'Author', 'Desc', 'Action, Drama', 'Legacy', 2, 'thumb', " +
                    "1, 100, 1, 2, 1, 3, 50, NULL, NULL, 1, 0, 1, '{\"a\":1}')",
            )
            database.execSQL(
                "INSERT INTO categories VALUES (" +
                    "1, 'Reading', 1, 0, 't', 0, 0, 0, 0, 0, 0)",
            )
            database.execSQL(
                "INSERT INTO chapters VALUES (" +
                    "1, 1, '/c1', 'Chapter 1', 'Scan', 1, 1, 12, 3, 1.5, 1, 10, 20, '{}', 2, 0)",
            )
            database.execSQL("INSERT INTO mangas_categories VALUES (1, 1, 1)")
            database.execSQL("INSERT INTO history VALUES (1, 1, 30, 40)")
            database.execSQL(
                "INSERT INTO manga_sync VALUES (" +
                    "1, 1, 1, 77, NULL, 'Track', 3.5, 20, 2, 8.0, 'https://track', 100, 200, 1)",
            )
            change(database)
        } finally {
            database.close()
        }
    }

    private suspend fun withWalV29Database(
        file: File,
        block: suspend () -> Unit,
    ) {
        createV29Database(file)
        val writer = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)

        try {
            writer.enableWriteAheadLogging()
            writer.rawQuery("PRAGMA journal_mode=WAL", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("wal", cursor.getString(0))
            }

            writer.rawQuery("PRAGMA wal_autocheckpoint = 0", null).use { cursor -> cursor.moveToFirst() }
            writer.execSQL("UPDATE mangas SET title = 'Legacy WAL' WHERE _id = 1")
            block()
        } finally {
            writer.close()
        }
    }

    private fun snapshotDirectory(directory: File): Map<String, DirectoryFile> {
        val files = directory.listFiles().orEmpty().sortedBy { file -> file.name }

        return files.associate { file ->
            val bytes = file.readBytes()

            file.name to DirectoryFile(bytes = bytes.toList(), hash = sha256(bytes))
        }
    }

    private fun sha256(file: File): String = sha256(file.readBytes())

    private fun sha256(bytes: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte) }

    private data class DirectoryFile(
        val bytes: List<Byte>,
        val hash: String,
    )

    private companion object {
        val V29_SCHEMA =
            listOf(
                "CREATE TABLE mangas (_id INTEGER PRIMARY KEY, source INTEGER, url TEXT, artist TEXT, " +
                    "author TEXT, description TEXT, genre TEXT, title TEXT, status INTEGER, thumbnail_url TEXT, " +
                    "favorite INTEGER, last_update INTEGER, initialized INTEGER, viewer INTEGER, hideTitle INTEGER, " +
                    "chapter_flags INTEGER, date_added INTEGER, filtered_scanlators TEXT, scanlator_priority TEXT, " +
                    "smart_merge_mode INTEGER, preferred_tracker INTEGER, update_strategy INTEGER, memo TEXT)",
                "CREATE TABLE chapters (_id INTEGER PRIMARY KEY, manga_id INTEGER, url TEXT, name TEXT, " +
                    "scanlator TEXT, read INTEGER, bookmark INTEGER, last_page_read INTEGER, pages_left INTEGER, " +
                    "chapter_number REAL, source_order INTEGER, date_fetch INTEGER, date_upload INTEGER, memo TEXT, " +
                    "bookmark_color INTEGER, blacklisted INTEGER)",
                "CREATE TABLE categories (_id INTEGER PRIMARY KEY, name TEXT, sort INTEGER, flags INTEGER, " +
                    "manga_order TEXT, parent_id INTEGER, tracker_status INTEGER, update_interval INTEGER, " +
                    "update_last_run INTEGER, date_added INTEGER, date_modified INTEGER)",
                "CREATE TABLE mangas_categories (_id INTEGER PRIMARY KEY, manga_id INTEGER, category_id INTEGER)",
                "CREATE TABLE history (history_id INTEGER PRIMARY KEY, history_chapter_id INTEGER, " +
                    "history_last_read INTEGER, history_time_read INTEGER)",
                "CREATE TABLE manga_sync (_id INTEGER PRIMARY KEY, manga_id INTEGER, sync_id INTEGER, " +
                    "remote_id INTEGER, library_id INTEGER, title TEXT, last_chapter_read REAL, " +
                    "total_chapters INTEGER, status INTEGER, score REAL, remote_url TEXT, start_date INTEGER, " +
                    "finish_date INTEGER, private INTEGER)",
                "CREATE TABLE merged_manga (_id INTEGER PRIMARY KEY, merge_id INTEGER, manga_id INTEGER, " +
                    "priority INTEGER, is_info_manga INTEGER, get_chapter_updates INTEGER)",
            )
    }
}
