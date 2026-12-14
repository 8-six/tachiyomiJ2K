package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `legacy library keeps both media positions when the database is reopened`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val jdbcUrl = "jdbc:sqlite:${directory.resolve("reader.db")}"

            JdbcSqliteDriver(jdbcUrl, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertEquals(2, backup.restore(fixture()).getOrThrow())
                assertTrue(
                    library
                        .saveProgress(
                            key = MANGA,
                            chapterPath = MANGA_CHAPTER,
                            position = ReadingPosition.Page(6),
                            read = false,
                        ),
                )
                assertTrue(
                    library
                        .saveProgress(
                            key = NOVEL,
                            chapterPath = NOVEL_CHAPTER,
                            position = ReadingPosition.Text(225),
                            read = true,
                        ),
                )
                assertFalse(
                    library
                        .saveProgress(
                            key = NOVEL,
                            chapterPath = NOVEL_CHAPTER,
                            position = ReadingPosition.Page(8),
                            read = false,
                        ),
                )
                assertTrue(backup.restore(fixture()).isSuccess)
            }

            JdbcSqliteDriver(jdbcUrl, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                assertEquals(listOf(MANGA, NOVEL), library.getLibraryStream().first().map { it.key })
                val manga =
                    library
                        .getWork(MANGA)
                        ?.chapters
                        .orEmpty()
                        .single()
                val novel =
                    library
                        .getWork(NOVEL)
                        ?.chapters
                        .orEmpty()
                        .single()

                assertEquals(ReadingPosition.Page(6), manga.position)
                assertEquals(ReadingPosition.Text(225), novel.position)
                assertTrue(novel.isRead)
                assertTrue(novel.isBookmarked)
            }
        }

    @Test
    fun `writing the supported backup data and restoring it preserves every persisted field`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val output = ByteArrayOutputStream()
            val expected =
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)

                    assertTrue(backup.restore(fixture()).isSuccess)
                    assertTrue(backup.write(output).isSuccess)
                    library.snapshot()
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(ByteArrayInputStream(output.toByteArray())).isSuccess)

                assertEquals(expected, library.snapshot())
            }
        }

    @Test
    fun `a corrupt gzip backup does not change the library`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup = LibraryBackup(library, dispatcher)

                assertTrue(backup.restore(fixture()).isSuccess)

                val result = backup.restore(ByteArrayInputStream(byteArrayOf(0, 1, 2)))

                assertTrue(result.isFailure)
                assertEquals(2, library.snapshot().size)
            }
        }

    private fun fixture() =
        ByteArrayInputStream(checkNotNull(javaClass.getResource("/reader-legacy.tachibk")).readBytes())

    private companion object {
        val MANGA = WorkKey(1901, "/manga/fixture")
        val NOVEL = WorkKey(2901, "/novel/fixture")
        const val MANGA_CHAPTER = "/manga/fixture/ch1"
        const val NOVEL_CHAPTER = "/novel/fixture/ch1"
    }
}
