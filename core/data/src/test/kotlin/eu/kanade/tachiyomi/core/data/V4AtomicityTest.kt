package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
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
class V4AtomicityTest {
    private val workKey = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `update work metadata and genres rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalWrites =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { database ->
                        database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                        database.libraryQueries.insertWorkGenre(work_id = 1L, position = 0L, name = "Old")
                    },
                    operation = { database ->
                        LibraryEditingRepository(database, dispatcher).updateWorkMetadata(
                            key = workKey,
                            metadata =
                                WorkMetadata(
                                    author = "New author",
                                    genres = listOf("First", "Second"),
                                    memo = """{"updated":true}""",
                                ),
                        )
                    },
                )

            assertTrue(totalWrites > 1)
        }

    @Test
    fun `saving a chapter batch rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val totalWrites =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { database ->
                        database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                    },
                    operation = { database ->
                        ChapterRepository(database, dispatcher).saveChapters(
                            key = workKey,
                            chapters =
                                listOf(
                                    ChapterRecord(path = "/ch1", title = "One"),
                                    ChapterRecord(path = "/ch2", title = "Two"),
                                ),
                        )
                    },
                )

            assertTrue(totalWrites > 1)
        }

    @Test
    fun `replacing merged members rolls back on failure at any statement`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val memberA = WorkKey(sourceId = 2L, path = "/a")
            val memberB = WorkKey(sourceId = 3L, path = "/b")
            val totalWrites =
                assertStatementFailuresRollBack(
                    dispatcher = dispatcher,
                    seed = { database ->
                        val mergeId = database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/work"))
                        val memberAId =
                            database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/a"))

                        database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 3L, path = "/b"))
                        database.libraryQueries.insertMergedMember(
                            merge_id = mergeId,
                            work_id = memberAId,
                            priority = 5L,
                            is_info = true,
                            get_chapter_updates = false,
                        )
                    },
                    operation = { database ->
                        MergeRepository(database, dispatcher).replaceMembers(
                            mergeKey = workKey,
                            members =
                                listOf(
                                    MergedMemberRecord(memberKey = memberB, priority = 1),
                                    MergedMemberRecord(memberKey = memberA, priority = 2),
                                ),
                        )
                    },
                )

            assertTrue(totalWrites > 1)
        }

    private suspend fun assertStatementFailuresRollBack(
        dispatcher: CoroutineDispatcher,
        seed: (TachiDatabase) -> Unit,
        operation: suspend (TachiDatabase) -> Boolean,
    ): Int {
        val totalStatements =
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)

                    seed(database)
                    driver.disableFailure()
                    val isSucceeded = operation(database)

                    assertTrue(isSucceeded)
                    driver.writes
                }
            }

        assertTrue(totalStatements > 1)

        for (statement in 1..totalStatements) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)

                    seed(database)
                    driver.disableFailure()
                    val library = LibraryRepository(database, dispatcher)
                    val before = library.fullSnapshot()

                    driver.failAt(statement)
                    val error =
                        try {
                            val isResult = operation(database)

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
