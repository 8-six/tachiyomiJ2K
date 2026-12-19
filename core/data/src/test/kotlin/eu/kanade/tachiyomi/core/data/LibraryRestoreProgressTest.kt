package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRestoreProgressTest {
    @Test
    fun `the restore counts every work, restored or skipped, out of the backup total`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val steps = mutableListOf<String>()
                val state =
                    LibraryState(
                        works =
                            listOf(
                                record(path = "/a", title = "First"),
                                record(path = "/a", title = "Duplicate"),
                                record(path = "/c", title = "Third"),
                            ),
                    )

                library.restore(state = state) { done, total, title -> steps += "$done/$total $title" }

                assertEquals(listOf("1/3 First", "2/3 Duplicate", "3/3 Third"), steps)
            }
        }

    @Test
    fun `a restore without the library reports no work progress`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                var calls = 0

                library.restore(
                    state = LibraryState(works = listOf(record(path = "/a", title = "First"))),
                    options = LibraryRestoreOptions(isRestoreLibrary = false),
                ) { _, _, _ -> calls += 1 }

                assertEquals(0, calls)
            }
        }

    private fun record(
        path: String,
        title: String,
    ): WorkRecord =
        WorkRecord(
            work =
                Work(
                    key = WorkKey(sourceId = 1L, path = path),
                    title = title,
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
        )
}
