package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.sql.Connection
import java.sql.DriverManager
import java.util.Calendar
import java.util.Locale

class DatabaseExportTest {
    @TempDir
    lateinit var folder: File

    private val databaseFile by lazy { File(folder, "tachi.db") }
    private val workDirectory by lazy { File(folder, "work") }
    private var reader: Connection? = null

    @AfterEach
    fun closeReader() {
        reader?.close()
    }

    @Test
    fun `the copy holds commits still in the wal and opens as one file`() =
        runTest {
            openLibrary().use { driver ->
                seed(driver)

                assertTrue(File(databaseFile.path + "-wal").length() > 0, "the rows wait in the WAL")

                val output = ByteArrayOutputStream()
                val result = exporter(driver).export(output)
                val exported = File(folder, "exported.db").apply { writeBytes(output.toByteArray()) }

                assertTrue(result.isSuccess, result.toString())
                // A header without WAL journaling (byte 18 is 1) needs no -wal or -shm next to it.
                assertEquals(1, exported.readBytes()[JOURNAL_VERSION_OFFSET].toInt())

                openFile(exported).use { copy ->
                    assertEquals(listOf("Berserk", "Monster"), titles(copy))
                }
            }
        }

    @Test
    fun `plugin storage stays out of the copy, freed pages included`() =
        runTest {
            openLibrary().use { driver ->
                seed(driver)

                val output = ByteArrayOutputStream()

                exporter(driver).export(output).getOrThrow()
                val exported = File(folder, "exported.db").apply { writeBytes(output.toByteArray()) }

                openFile(exported).use { copy -> assertEquals(0L, count(copy, "novel_plugin_storage")) }
                assertFalse(output.toByteArray().toString(Charsets.ISO_8859_1).contains(SECRET))
                assertEquals(1L, count(driver, "novel_plugin_storage"), "the library keeps its own storage")
            }
        }

    @Test
    fun `a failed write reports the error, closes the stream and leaves no copy`() =
        runTest {
            openLibrary().use { driver ->
                seed(driver)

                // The export closes the stream, which the assertion below checks.
                @Suppress("MissingUseCall")
                val output = FailingOutput()
                val result = exporter(driver).export(output)

                assertEquals("disk full", result.exceptionOrNull()?.message)
                assertTrue(output.isClosed)
                assertArrayEquals(emptyArray<String>(), workDirectory.list().orEmpty())
            }
        }

    @Test
    fun `a missing database file fails without writing`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val output = ByteArrayOutputStream()
                val result = exporter(driver).export(output)

                assertTrue(result.isFailure)
                assertEquals(0, output.size())
                assertArrayEquals(emptyArray<String>(), workDirectory.list().orEmpty())
            }
        }

    @Test
    fun `the file name follows j2k's`() {
        val date = Calendar.getInstance(Locale.US).apply { set(2026, Calendar.DECEMBER, 18, 10, 30) }.time

        assertEquals("tachiyomi_2026-12-18_10-30.db", DatabaseExport.fileName(date))
    }

    private fun TestScope.exporter(driver: SqlDriver) =
        DatabaseExport(
            database = TachiDatabase(driver),
            databaseFile = databaseFile,
            workDirectory = workDirectory,
            openCopy = ::openFile,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

    // A file database in WAL mode. The driver closes its connection after each statement, and the last connection
    // to close folds the WAL into the file, so a reader stays open to keep the latest commits in the WAL, as the
    // app's own connections do.
    private fun openLibrary(): SqlDriver {
        val driver = openFile(databaseFile)

        TachiDatabase.Schema.create(driver)
        pragma(driver, "journal_mode = WAL")
        reader = DriverManager.getConnection("jdbc:sqlite:${databaseFile.path}")
        reader?.createStatement()?.use { statement -> statement.executeQuery("SELECT COUNT(*) FROM work").close() }

        return driver
    }

    private fun seed(driver: SqlDriver) {
        listOf("Monster", "Berserk").forEachIndexed { index, title ->
            driver.execute(
                identifier = null,
                sql = "INSERT INTO work(source_id, path, title, kind, favorite) VALUES (1, ?, ?, 'MANGA', 1)",
                parameters = 2,
            ) {
                bindString(0, "/work/$index")
                bindString(1, title)
            }
        }

        driver.execute(
            identifier = null,
            sql = "INSERT INTO novel_plugin_storage(plugin_id, key, value) VALUES ('plugin', 'session', ?)",
            parameters = 1,
        ) {
            bindString(0, SECRET)
        }
    }

    private fun openFile(file: File): SqlDriver = JdbcSqliteDriver("jdbc:sqlite:${file.path}")

    private fun pragma(
        driver: SqlDriver,
        statement: String,
    ) {
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA $statement",
            mapper = { cursor -> QueryResult.Value(cursor.next().value) },
            parameters = 0,
        )
    }

    private fun titles(driver: SqlDriver): List<String> {
        val titles =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT title FROM work ORDER BY title",
                mapper = { cursor ->
                    QueryResult.Value(
                        buildList {
                            while (cursor.next().value) add(checkNotNull(cursor.getString(0)))
                        },
                    )
                },
                parameters = 0,
            )

        return titles.value
    }

    private fun count(
        driver: SqlDriver,
        table: String,
    ): Long {
        val count =
            driver.executeQuery(
                identifier = null,
                sql = "SELECT COUNT(*) FROM $table",
                mapper = { cursor ->
                    cursor.next()
                    QueryResult.Value(checkNotNull(cursor.getLong(0)))
                },
                parameters = 0,
            )

        return count.value
    }

    private class FailingOutput : OutputStream() {
        var isClosed = false
            private set

        override fun write(b: Int): Unit = throw IOException("disk full")

        override fun write(
            b: ByteArray,
            off: Int,
            len: Int,
        ): Unit = throw IOException("disk full")

        override fun close() {
            isClosed = true
        }
    }

    private companion object {
        const val SECRET = "session-token-7f3a9c"
        const val JOURNAL_VERSION_OFFSET = 18
    }
}
