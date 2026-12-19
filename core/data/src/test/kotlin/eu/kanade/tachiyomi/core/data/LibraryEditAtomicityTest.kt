package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryEditAtomicityTest {
    @Test
    fun `remove category rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalStatements =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { queries ->
                        val workId = queries.insertWorkRow(WorkSeed())
                        val categoryId = queries.insertCategoryRow(name = "A", kind = MediaKind.MANGA)

                        queries.insertCategoryRow(name = "B", kind = MediaKind.MANGA)
                        queries.attachCategory(workId = workId, categoryId = categoryId)
                    },
                    operation = { editor ->
                        editor.removeCategory(CategoryKey(kind = MediaKind.MANGA, name = "A")) != null
                    },
                )

            assertTrue(totalStatements > 1)
        }

    @Test
    fun `reorder categories rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalStatements =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { queries ->
                        queries.insertCategoryRow(name = "A", kind = MediaKind.MANGA, order = 0L)
                        queries.insertCategoryRow(name = "B", kind = MediaKind.MANGA, order = 1L)
                        queries.insertCategoryRow(name = "C", kind = MediaKind.MANGA, order = 2L)
                    },
                    operation = { editor ->
                        editor.reorderCategories(MediaKind.MANGA, listOf("C", "A", "B"))
                    },
                )

            assertTrue(totalStatements > 2)
        }

    @Test
    fun `move work rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalStatements =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { queries ->
                        val workId = queries.insertWorkRow(WorkSeed())
                        val categoryId = queries.insertCategoryRow(name = "A", kind = MediaKind.MANGA)

                        queries.insertCategoryRow(name = "B", kind = MediaKind.MANGA)
                        queries.attachCategory(workId = workId, categoryId = categoryId)
                    },
                    operation = { editor ->
                        editor.moveWork(
                            key = WorkKey(sourceId = 1L, path = "/work"),
                            from = CategoryKey(kind = MediaKind.MANGA, name = "A"),
                            to = CategoryKey(kind = MediaKind.MANGA, name = "B"),
                        )
                    },
                )

            assertTrue(totalStatements > 1)
        }

    @Test
    fun `add to library rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalStatements =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { queries ->
                        queries.insertCategoryRow(name = "Reading", kind = MediaKind.NOVEL)
                    },
                    operation = { editor ->
                        editor.addToLibrary(
                            work =
                                Work(
                                    key = WorkKey(sourceId = 3L, path = "/novel"),
                                    title = "Novel",
                                    kind = MediaKind.NOVEL,
                                    isFavorite = true,
                                ),
                            categories = listOf(CategoryKey(kind = MediaKind.NOVEL, name = "Reading")),
                        )
                    },
                )

            assertTrue(totalStatements > 1)
        }

    @Test
    fun `remove from library rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalStatements =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { queries ->
                        val workId = queries.insertWorkRow(WorkSeed())
                        val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

                        queries.attachCategory(workId = workId, categoryId = categoryId)
                        queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch1", isRead = true))
                        queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 50L)
                    },
                    operation = { editor ->
                        editor.removeFromLibrary(WorkKey(sourceId = 1L, path = "/work"))
                    },
                )

            assertTrue(totalStatements > 1)
        }

    private suspend fun assertStatementFailuresRollBack(
        dispatcher: CoroutineDispatcher,
        seed: (LibraryQueries) -> Unit,
        operation: suspend (LibraryEditingRepository) -> Boolean,
    ): Int {
        val totalStatements =
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)

                    seed(database.libraryQueries)
                    driver.disableFailure()
                    val editor = LibraryEditingRepository(database, dispatcher)
                    val isSucceeded = operation(editor)

                    assertTrue(isSucceeded)
                    driver.writes
                }
            }

        for (statement in 1..totalStatements) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)

                    seed(database.libraryQueries)
                    driver.disableFailure()
                    val library = LibraryRepository(database, dispatcher)
                    val editor = LibraryEditingRepository(database, dispatcher)
                    val before = library.fullSnapshot()

                    driver.failAt(statement)
                    val error =
                        try {
                            val isResult = operation(editor)

                            assertTrue(isResult, "statement $statement did not fail")
                            null
                        } catch (caught: SQLException) {
                            caught
                        }

                    driver.disableFailure()
                    assertNotNull(error, "statement $statement must fail")
                    assertEquals(before, library.fullSnapshot(), "statement $statement left data")
                }
            }
        }

        return totalStatements
    }
}
