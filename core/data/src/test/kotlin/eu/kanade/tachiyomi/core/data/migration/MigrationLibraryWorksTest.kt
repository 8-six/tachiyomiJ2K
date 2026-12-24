package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MigrationLibraryWorksTest {
    @Test
    fun `library works skip non-favorites, local and merged works and name installed sources`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(
                    LibraryState(
                        works =
                            listOf(
                                record(WorkKey(1L, "/a"), "Alpha"),
                                record(WorkKey(2L, "/b"), "Beta"),
                                record(WorkKey(1L, "/gone"), "Gone", isFavorite = false),
                                record(WorkKey(0L, "/local"), "Local"),
                                record(WorkKey(MERGED_SOURCE_ID, "merged:1"), "Merged"),
                            ),
                    ),
                )
                val online =
                    ScriptedOnlineSource(
                        options = listOf(MigrationSourceOption(id = 1L, name = "MangaDex", language = "en")),
                    )
                val repository = MigrationRepository(database, dispatcher, onlineSource = online)

                val works = repository.libraryWorks().sortedBy(MigrationLibraryWork::title)

                assertEquals(listOf("Alpha", "Beta"), works.map(MigrationLibraryWork::title))
                assertEquals("MangaDex", works[0].sourceName)
                assertEquals("en", works[0].sourceLanguage)
                assertEquals(null, works[1].sourceName)
            }
        }

    @Test
    fun `an installed source the obsolete ids name is marked and a missing one is not`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                LibraryRepository(database, dispatcher).restore(
                    LibraryState(
                        works =
                            listOf(
                                record(WorkKey(1L, "/a"), "Alpha"),
                                record(WorkKey(2L, "/b"), "Beta"),
                                record(WorkKey(3L, "/c"), "Gamma"),
                            ),
                    ),
                )
                val online =
                    ScriptedOnlineSource(
                        options =
                            listOf(
                                MigrationSourceOption(id = 1L, name = "MangaDex", language = "en"),
                                MigrationSourceOption(id = 2L, name = "Comick", language = "en"),
                            ),
                    )
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        onlineSource = online,
                        sources = MigrationSourceFacts(obsoleteIds = { setOf(2L, 3L) }),
                    )

                val works = repository.libraryWorks().sortedBy(MigrationLibraryWork::title)

                assertFalse(works[0].isSourceObsolete)
                assertTrue(works[1].isSourceObsolete)
                // J2K labels a source that is not installed as such, never as orphaned.
                assertFalse(works[2].isSourceObsolete)
            }
        }

    @Test
    fun `a missing source goes by its saved name and installed ones are remembered`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val remembered = mutableMapOf<Long, String>()
                val names =
                    object : MigrationSourceNames {
                        override fun name(sourceId: Long): String? = "Gone Reader".takeIf { sourceId == 2L }

                        override fun remember(names: Map<Long, String>) {
                            remembered += names
                        }
                    }

                LibraryRepository(database, dispatcher).restore(
                    LibraryState(works = listOf(record(WorkKey(1L, "/a"), "Alpha"), record(WorkKey(2L, "/b"), "Beta"))),
                )
                val online =
                    ScriptedOnlineSource(
                        options = listOf(MigrationSourceOption(id = 1L, name = "MangaDex", language = "en")),
                    )
                val repository =
                    MigrationRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        onlineSource = online,
                        sources = MigrationSourceFacts(names = names),
                    )

                val works = repository.libraryWorks().sortedBy(MigrationLibraryWork::title)

                assertEquals(listOf(null, "Gone Reader"), works.map(MigrationLibraryWork::savedSourceName))
                assertEquals(null, works[1].sourceName)
                assertEquals(mapOf(1L to "MangaDex"), remembered.toMap())
            }
        }

    private fun record(
        key: WorkKey,
        title: String,
        isFavorite: Boolean = true,
    ): WorkRecord = WorkRecord(work = Work(key = key, title = title, kind = MediaKind.MANGA, isFavorite = isFavorite))
}
