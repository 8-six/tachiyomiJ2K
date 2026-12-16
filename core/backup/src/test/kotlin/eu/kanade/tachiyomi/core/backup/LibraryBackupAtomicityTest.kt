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

    @Test
    fun `runtime database failure rolls back preferences and the library and returns failure`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val initialApp = runtimeRollbackAppValues()
            val initialSource = runtimeRollbackSourceValues()
            val appStore = InMemoryBackupPreferenceStore(initialApp)
            val sourceStore = InMemoryBackupPreferenceStore(initialSource)
            val provider =
                object : BackupSourcePreferenceProvider {
                    override fun stores(): Map<String, BackupPreferenceStore> = mapOf("source_5" to sourceStore)

                    override fun store(sourceKey: String): BackupPreferenceStore? =
                        sourceStore.takeIf { sourceKey == "source_5" }
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val backup =
                        LibraryBackup(
                            library = library,
                            ioDispatcher = dispatcher,
                            preferenceStore = appStore,
                            sourcePreferenceProvider = provider,
                        )

                    driver.disableFailure()
                    library.restore(seedState())
                    val before = library.fullSnapshot()

                    driver.failAt(
                        writeNumber = 3,
                        failure = { IllegalStateException("Injected runtime database failure") },
                    )
                    val result = backup.restoreWithReport(BackupFixtures.stream(runtimeRollbackPayload()))

                    assertTrue(result.isFailure)
                    assertTrue(result.exceptionOrNull() is IllegalStateException)
                    assertEquals(before, library.fullSnapshot())
                    assertEquals(initialApp, appStore.getAll())
                    assertEquals(initialSource, sourceStore.getAll())
                }
            }
        }

    private fun runtimeRollbackPayload(): LegacyBackup =
        BackupFixtures.sampleBackup().copy(
            preferences =
                listOf(
                    LegacyPreference("existing", LegacyPreferenceValue.StringValue("new")),
                    LegacyPreference("added", LegacyPreferenceValue.IntValue(7)),
                    LegacyPreference(
                        "library_sorting_mode",
                        LegacyPreferenceValue.StringValue("DATE_ADDED,ASCENDING"),
                    ),
                    LegacyPreference("extension_installer", LegacyPreferenceValue.StringValue("PRIVATE")),
                    LegacyPreference(
                        "extension_repos",
                        LegacyPreferenceValue.StringSetValue(listOf("https://new.test")),
                    ),
                    LegacyPreference("extension_repo_metadata", LegacyPreferenceValue.StringValue("{}")),
                ),
            sourcePreferences =
                listOf(
                    LegacySourcePreferences(
                        sourceKey = "source_5",
                        prefs =
                            listOf(
                                LegacyPreference("existing", LegacyPreferenceValue.IntValue(9)),
                                LegacyPreference("added", LegacyPreferenceValue.BooleanValue(true)),
                            ),
                    ),
                ),
        )

    private fun runtimeRollbackAppValues(): Map<String, BackupPreferenceValue> =
        mapOf(
            "existing" to BackupPreferenceValue.StringValue("old"),
            "library_sorting_mode" to BackupPreferenceValue.IntValue(2),
            "extension_installer" to BackupPreferenceValue.StringValue("SHIZUKU"),
            "extension_repos" to BackupPreferenceValue.StringSetValue(setOf("https://old.test")),
            "untouched" to BackupPreferenceValue.LongValue(42L),
        )

    private fun runtimeRollbackSourceValues(): Map<String, BackupPreferenceValue> =
        mapOf(
            "existing" to BackupPreferenceValue.IntValue(2),
            "untouched" to BackupPreferenceValue.StringValue("keep"),
        )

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
