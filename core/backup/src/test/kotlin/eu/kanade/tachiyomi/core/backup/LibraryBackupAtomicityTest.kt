package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupAtomicityTest {
    @Test
    fun `failure on any write rolls back the whole restore`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sample = BackupFixtures.sampleBackup()
            val totalWrites =
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                    FailingDriver(delegate).use { driver ->
                        val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                        val backup = LibraryBackup(library, dispatcher)

                        driver.disableFailure()
                        assertTrue(backup.restoreWithReport(BackupFixtures.stream(sample)).isSuccess)

                        driver.writes
                    }
                }

            assertTrue(totalWrites > 0)

            for (writeNumber in 1..totalWrites) {
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                    FailingDriver(delegate).use { driver ->
                        driver.failAt(writeNumber)
                        val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                        val backup = LibraryBackup(library, dispatcher)

                        val result = backup.restoreWithReport(BackupFixtures.stream(sample))

                        assertTrue(result.isFailure, "write $writeNumber must fail")
                        assertEquals(LibraryState(), library.fullSnapshot(), "write $writeNumber left data")
                    }
                }
            }
        }

    @Test
    fun `failure in the middle of a restore keeps the previous library state`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)

                    driver.disableFailure()
                    library.restore(seedState())
                    val before = library.fullSnapshot()

                    driver.failAt(3)
                    val result = backup.restoreWithReport(BackupFixtures.sampleStream())

                    assertTrue(result.isFailure)
                    assertEquals(before, library.fullSnapshot())
                }
            }
        }

    @Test
    fun `a corrupt payload is rejected before any write`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup = LibraryBackup(library, dispatcher)

                    driver.disableFailure()

                    val result = backup.restoreWithReport(ByteArrayInputStream(byteArrayOf(0, 1, 2)))

                    assertTrue(result.isFailure)
                    assertEquals(0, driver.writes)
                    assertEquals(LibraryState(), library.fullSnapshot())
                }
            }
        }

    private fun seedState(): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Keep", kind = MediaKind.MANGA, order = 1)),
            works =
                listOf(
                    WorkRecord(
                        work =
                            Work(
                                key = WorkKey(sourceId = 999, path = "/keep"),
                                title = "Keep me",
                                kind = MediaKind.MANGA,
                                isFavorite = true,
                            ),
                        chapters =
                            listOf(
                                Chapter(
                                    path = "/keep/c1",
                                    title = "Keep chapter",
                                    sourceOrder = 1,
                                    position = ReadingPosition.Page(7),
                                    isRead = true,
                                    isBookmarked = false,
                                ),
                            ),
                    ),
                ),
        )
}
