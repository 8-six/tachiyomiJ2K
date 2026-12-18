package eu.kanade.tachiyomi.core.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class BackupRestoreCheckTest {
    @Test
    fun `inspect reads the sources with their stored names and the trackers without restoring`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val backup =
                    BackupFixtures.sampleBackup().copy(
                        sources = listOf(LegacySource(name = "Manga source", sourceId = 100)),
                    )
                val contents = LibraryBackup(library, dispatcher).inspect(BackupFixtures.stream(backup)).getOrThrow()

                assertEquals(2, contents.workCount)
                assertEquals(mapOf(100L to "Manga source", 200L to ""), contents.sources)
                assertEquals(
                    backup.entries
                        .flatMap { it.tracking }
                        .map { it.syncId }
                        .toSet(),
                    contents.trackerIds,
                )
                assertTrue(library.fullSnapshot().works.isEmpty())
            }
        }

    @Test
    fun `inspect fails on a file that is not a backup`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val backup = LibraryBackup(LibraryRepository(TachiDatabase(driver), dispatcher), dispatcher)
                val result = backup.inspect(ByteArrayInputStream(byteArrayOf(1)))

                assertTrue(result.isFailure)
            }
        }

    @Test
    fun `check lists sources not installed and trackers logged out, sorted, by name or id`() {
        val contents =
            BackupContents(
                workCount = 3,
                sources = mapOf(1L to "Zeta", 2L to "Alpha", 3L to "", 4L to "Installed"),
                trackerIds = setOf(1, 2, 3),
            )
        val check =
            contents.check(
                isSourceInstalled = { sourceId -> sourceId == 4L },
                loggedOutTrackerName = { syncId ->
                    when (syncId) {
                        1 -> "MyAnimeList"
                        3 -> "Kitsu"
                        else -> null
                    }
                },
            )

        assertEquals(listOf("3", "Alpha", "Zeta"), check.missingSources)
        assertEquals(listOf("Kitsu", "MyAnimeList"), check.missingTrackers)
    }

    @Test
    fun `check is empty when every source is installed and every tracker logged in`() {
        val contents = BackupContents(workCount = 1, sources = mapOf(1L to "A"), trackerIds = setOf(1))
        val check = contents.check(isSourceInstalled = { true }, loggedOutTrackerName = { null })

        assertEquals(BackupRestoreCheck(), check)
    }
}
