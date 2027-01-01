package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class ClearDatabaseRepositoryTest {
    @Test
    fun `counts non library works per source and leaves out library works and merge members`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries

            queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))
            queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/a", isFavorite = false))
            queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/b", isFavorite = false))
            queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/c", isFavorite = false))
            mergeInto(queries, sourceId = 3L)

            val counts = repository.getNonLibrarySources().sortedBy { it.sourceId }

            val expected =
                listOf(
                    NonLibrarySourceCount(sourceId = 1L, works = 2L),
                    NonLibrarySourceCount(sourceId = 2L, works = 1L),
                )

            assertEquals(expected, counts)
        }

    @Test
    fun `an empty database has no sources to clear`() =
        withDatabase { database, repository ->
            database.libraryQueries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))

            assertTrue(repository.getNonLibrarySources().isEmpty())
        }

    @Test
    fun `clear removes non library works of the chosen sources with their rows and keeps the library`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries
            val library = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))
            val stray = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/stray", isFavorite = false))
            val other = queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/other", isFavorite = false))

            queries.insertChapterRow(library, ChapterSeed(path = "/l1", isRead = false))
            queries.insertHistoryRow(library, "/l1", lastRead = 10L)
            queries.insertChapterRow(stray, ChapterSeed(path = "/s1", isRead = true))
            queries.insertHistoryRow(stray, "/s1", lastRead = 20L)
            queries.insertTrackingRow(stray)

            repository.clear(sourceIds = listOf(1L), isKeepingRead = false)

            assertNull(queries.workByKey(source_id = 1L, path = "/stray").executeAsOneOrNull())
            assertTrue(queries.chapters(stray).executeAsList().isEmpty())
            assertTrue(queries.historyByWork(stray).executeAsList().isEmpty())
            assertTrue(queries.trackingByWork(stray).executeAsList().isEmpty())
            assertNotNull(queries.workByKey(source_id = 1L, path = "/lib").executeAsOneOrNull())
            assertEquals(listOf("/l1"), queries.chapters(library).executeAsList().map { it.path })
            assertEquals(1, queries.historyByWork(library).executeAsList().size)
            assertNotNull(queries.workByKey(source_id = 2L, path = "/other").executeAsOneOrNull())
            assertEquals(other, queries.workByKey(source_id = 2L, path = "/other").executeAsOne().id)
        }

    @Test
    fun `keeping read entries keeps works with a read chapter or reading progress`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries
            val read = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/read", isFavorite = false))
            val started = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/started", isFavorite = false))
            val forgotten = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/forgotten", isFavorite = false))
            val unread = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/unread", isFavorite = false))

            // Its history was removed, which leaves the page in the chapter.
            queries.insertChapterRow(forgotten, ChapterSeed(path = "/f1", position = 4L, isRead = false))
            queries.insertChapterRow(read, ChapterSeed(path = "/r1", isRead = true))
            queries.insertChapterRow(started, ChapterSeed(path = "/p1", isRead = false))
            queries.insertHistoryRow(started, "/p1", lastRead = 5L)
            queries.insertChapterRow(unread, ChapterSeed(path = "/u1", isRead = false))

            repository.clear(sourceIds = setOf(1L), isKeepingRead = true)

            assertNotNull(queries.workByKey(source_id = 1L, path = "/read").executeAsOneOrNull())
            assertNotNull(queries.workByKey(source_id = 1L, path = "/started").executeAsOneOrNull())
            assertNotNull(queries.workByKey(source_id = 1L, path = "/forgotten").executeAsOneOrNull())
            assertNull(queries.workByKey(source_id = 1L, path = "/unread").executeAsOneOrNull())
        }

    @Test
    fun `merged members and their merge are never cleared`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries
            val (merge, _) = mergeInto(queries, sourceId = 3L)

            repository.clear(sourceIds = listOf(3L), isKeepingRead = false)

            assertNotNull(queries.workByKey(source_id = 3L, path = "/member").executeAsOneOrNull())
            assertEquals(listOf("/member"), queries.mergedMembers(merge).executeAsList().map { it.member_path })
        }

    @Test
    fun `clear drops history that never recorded a read`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries
            val library = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))

            queries.insertChapterRow(library, ChapterSeed(path = "/l1"))
            queries.insertChapterRow(library, ChapterSeed(path = "/l2"))
            queries.insertHistoryRow(library, "/l1", lastRead = 0L)
            queries.insertHistoryRow(library, "/l2", lastRead = 9L)

            repository.clear(sourceIds = listOf(2L), isKeepingRead = true)

            assertEquals(listOf("/l2"), queries.historyByWork(library).executeAsList().map { it.chapter_path })
            assertEquals(2, queries.chapters(library).executeAsList().size)
        }

    @Test
    fun `no source chosen changes nothing`() =
        withDatabase { database, repository ->
            val queries = database.libraryQueries
            val library = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))

            queries.insertChapterRow(library, ChapterSeed(path = "/l1"))
            queries.insertHistoryRow(library, "/l1", lastRead = 0L)
            queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/stray", isFavorite = false))

            repository.clear(sourceIds = emptyList(), isKeepingRead = false)

            assertNotNull(queries.workByKey(source_id = 1L, path = "/stray").executeAsOneOrNull())
            assertEquals(1, queries.historyByWork(library).executeAsList().size)
        }

    @Test
    fun `a failure rolls the whole clear back`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                delegate.execute(null, "PRAGMA foreign_keys = ON", 0)
                FailingDriver(delegate).use { driver ->
                    val database = TachiDatabase(driver)
                    val queries = database.libraryQueries
                    val library = queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/lib", isFavorite = true))

                    queries.insertChapterRow(library, ChapterSeed(path = "/l1"))
                    queries.insertHistoryRow(library, "/l1", lastRead = 0L)
                    queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/stray", isFavorite = false))
                    val repository = ClearDatabaseRepository(database, dispatcher)

                    // The second write is the history cleanup, after the works were deleted.
                    driver.failAt(writeNumber = 2)
                    val failure =
                        try {
                            repository.clear(sourceIds = listOf(1L), isKeepingRead = false)
                            null
                        } catch (error: SQLException) {
                            error
                        }

                    driver.disableFailure()
                    assertNotNull(failure)
                    assertNotNull(queries.workByKey(source_id = 1L, path = "/stray").executeAsOneOrNull())
                    assertEquals(1, queries.historyByWork(library).executeAsList().size)
                }
            }
        }

    private fun mergeInto(
        queries: LibraryQueries,
        sourceId: Long,
    ): Pair<Long, Long> {
        val merge = queries.insertWorkRow(WorkSeed(sourceId = 99L, path = "/merge", isFavorite = true))
        val member = queries.insertWorkRow(WorkSeed(sourceId = sourceId, path = "/member", isFavorite = false))

        queries.insertMergedMember(
            merge_id = merge,
            work_id = member,
            priority = 0L,
            is_info = false,
            get_chapter_updates = true,
        )

        return merge to member
    }

    private fun LibraryQueries.insertTrackingRow(workId: Long) {
        insertTracking(
            work_id = workId,
            sync_id = 1L,
            library_id = 0L,
            media_id = 1L,
            tracking_url = "",
            title = "",
            last_chapter_read = 0.0,
            total_chapters = 0L,
            score = 0.0,
            status = 0L,
            started_reading_date = 0L,
            finished_reading_date = 0L,
            is_private = false,
        )
    }

    private fun withDatabase(block: suspend TestScope.(TachiDatabase, ClearDatabaseRepository) -> Unit) =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                driver.execute(null, "PRAGMA foreign_keys = ON", 0)
                val database = TachiDatabase(driver)

                block(database, ClearDatabaseRepository(database, dispatcher))
            }
        }
}
