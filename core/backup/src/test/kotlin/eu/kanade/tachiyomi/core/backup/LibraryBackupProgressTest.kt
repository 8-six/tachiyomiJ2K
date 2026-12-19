package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryBackupProgressTest {
    @Test
    fun `a restore counts each work out of the backup's total`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val backup = LibraryBackup(LibraryRepository(TachiDatabase(driver), dispatcher), dispatcher)
                val steps = mutableListOf<Pair<Int, Int>>()
                val result =
                    backup.restoreWithReport(
                        input = BackupFixtures.stream(BackupFixtures.sampleBackup()),
                        progress = { done, total, _ -> steps += done to total },
                    )
                val report = result.getOrThrow()

                assertEquals(2, report.restoredWorks)
                assertEquals(listOf(1 to 2, 2 to 2), steps)
            }
        }
}
