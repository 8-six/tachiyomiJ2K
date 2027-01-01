package eu.kanade.tachiyomi.core.data.update

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterSeed
import eu.kanade.tachiyomi.core.data.FailingDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertChapterRow
import eu.kanade.tachiyomi.core.data.insertHistoryRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class SourceChapterSyncTest {
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @Test
    fun `new chapters get the source order and staggered fetch dates with the newest latest`() =
        runTest {
            withDatabase { database ->
                val workId = database.libraryQueries.insertWorkRow(WorkSeed())
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val result =
                    sync.syncChapters(
                        key = key,
                        chapters =
                            listOf(
                                SourceChapter(path = "/c3", title = "Ch 3", chapterNumber = 3.0, dateUpload = 300L),
                                SourceChapter(path = "/c2", title = "Ch 2", chapterNumber = 2.0, scanlator = "Scan"),
                                SourceChapter(path = "/c1", title = "Ch 1", chapterNumber = 1.0, dateUpload = 100L),
                            ),
                        fetchedAt = 1_000L,
                    )
                val rows = database.libraryQueries.chapters(workId).executeAsList()

                assertEquals(ChapterSyncResult(added = listOf("/c3", "/c2", "/c1")), result)
                assertEquals(listOf("/c3", "/c2", "/c1"), rows.map { it.path })
                assertEquals(listOf(0L, 1L, 2L), rows.map { it.source_order })
                assertEquals(listOf(1_002L, 1_001L, 1_000L), rows.map { it.date_fetch })
                assertEquals(listOf(300L, 0L, 100L), rows.map { it.date_upload })
                assertEquals("Scan", rows[1].scanlator)
                assertEquals(2.0, rows[1].chapter_number)
                assertTrue(rows.all { !it.read && !it.bookmarked && it.position == 0L })
                assertEquals(300L, workLastUpdate(database))
            }
        }

    @Test
    fun `changed chapters are updated while reading state stays`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed())

                queries.insertChapterRow(workId, ChapterSeed(path = "/c1", title = "Old", sourceOrder = 5L))
                queries.insertChapterRow(workId, ChapterSeed(path = "/c2", title = "Same", sourceOrder = 0L))
                seedReadingState(queries = queries, workId = workId, path = "/c1")
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val result =
                    sync.syncChapters(
                        key = key,
                        chapters =
                            listOf(
                                SourceChapter(path = "/c2", title = "Same"),
                                SourceChapter(
                                    path = "/c1",
                                    title = "New",
                                    chapterNumber = 1.0,
                                    dateUpload = 10L,
                                    scanlator = "Scan",
                                    memo = """{"b":2}""",
                                ),
                            ),
                        fetchedAt = 1_000L,
                    )
                val row = queries.chapterByKey(work_id = workId, path = "/c1").executeAsOne()

                assertEquals(ChapterSyncResult(updated = 1), result)
                assertEquals(
                    Chapter(
                        work_id = workId,
                        path = "/c1",
                        title = "New",
                        source_order = 1L,
                        position = 7L,
                        read = true,
                        bookmarked = true,
                        scanlator = "Scan",
                        bookmark_color = 4L,
                        blacklisted = true,
                        date_fetch = 50L,
                        date_upload = 10L,
                        pages_left = 3L,
                        chapter_number = 1.0,
                        memo = """{"b":2}""",
                    ),
                    row,
                )
            }
        }

    @Test
    fun `a chapter stored without its memo gets it on the next refresh`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed())
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))
                val stored = SourceChapter(path = "/c1", title = "One")
                val fresh = SourceChapter(path = "/c2", title = "Two", memo = """{"slug":"b"}""")

                sync.syncChapters(key = key, chapters = listOf(stored), fetchedAt = 1_000L)
                sync.syncChapters(
                    key = key,
                    chapters = listOf(fresh, stored.copy(memo = """{"slug":"a"}""")),
                    fetchedAt = 2_000L,
                )

                assertEquals(
                    mapOf("/c2" to """{"slug":"b"}""", "/c1" to """{"slug":"a"}"""),
                    queries.chapters(workId).executeAsList().associate { row -> row.path to row.memo },
                )
            }
        }

    @Test
    fun `details replace the memo of the work and keep it when the source sends none`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries

                queries.insertWorkRow(WorkSeed())
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                sync.updateDetails(key, SourceWorkDetails(title = "A", memo = """{"slug":"a"}"""), refreshCover = false)
                sync.updateDetails(key, SourceWorkDetails(title = "A"), refreshCover = false)

                assertEquals(
                    """{"slug":"a"}""",
                    queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().memo,
                )
            }
        }

    @Test
    fun `chapters the source dropped are deleted with their history`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed())

                queries.insertChapterRow(workId, ChapterSeed(path = "/keep", sourceOrder = 0L))
                queries.insertChapterRow(workId, ChapterSeed(path = "/gone", sourceOrder = 1L))
                queries.insertHistoryRow(workId = workId, chapterPath = "/gone", lastRead = 10L)
                queries.insertHistoryRow(workId = workId, chapterPath = "/keep", lastRead = 20L)
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val result =
                    sync.syncChapters(
                        key = key,
                        chapters = listOf(SourceChapter(path = "/keep", title = "/keep")),
                        fetchedAt = 1_000L,
                    )

                assertEquals(ChapterSyncResult(removed = listOf("/gone")), result)
                assertEquals(listOf("/keep"), queries.chapters(workId).executeAsList().map { it.path })
                assertEquals(listOf("/keep"), queries.historyByWork(workId).executeAsList().map { it.chapter_path })
                assertEquals(0L, workLastUpdate(database))
            }
        }

    @Test
    fun `duplicate source paths keep the first entry`() =
        runTest {
            withDatabase { database ->
                val workId = database.libraryQueries.insertWorkRow(WorkSeed())
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val result =
                    sync.syncChapters(
                        key = key,
                        chapters =
                            listOf(
                                SourceChapter(path = "/a", title = "First"),
                                SourceChapter(path = "/b", title = "B"),
                                SourceChapter(path = "/a", title = "Second"),
                            ),
                        fetchedAt = 1_000L,
                    )
                val rows = database.libraryQueries.chapters(workId).executeAsList()

                assertEquals(listOf("/a", "/b"), result?.added)
                assertEquals(listOf("First", "B"), rows.map { it.title })
                assertEquals(listOf(0L, 1L), rows.map { it.source_order })
                assertEquals(listOf(1_001L, 1_000L), rows.map { it.date_fetch })
            }
        }

    @Test
    fun `an empty list changes nothing and an unknown work gives null`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed())

                queries.insertChapterRow(workId, ChapterSeed(path = "/c1"))
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val empty = sync.syncChapters(key = key, chapters = emptyList(), fetchedAt = 1_000L)
                val unknown =
                    sync.syncChapters(
                        key = WorkKey(sourceId = 1L, path = "/missing"),
                        chapters = listOf(SourceChapter(path = "/x", title = "X")),
                        fetchedAt = 1_000L,
                    )

                assertEquals(ChapterSyncResult(), empty)
                assertNull(unknown)
                assertEquals(listOf("/c1"), queries.chapters(workId).executeAsList().map { it.path })
            }
        }

    @Test
    fun `a chapter re-added under a new path keeps the read mark and first fetch time`() =
        runTest {
            withDatabase { database ->
                val queries = database.libraryQueries
                val workId = queries.insertWorkRow(WorkSeed())

                queries.insertChapterRecord(
                    work_id = workId,
                    path = "/old5",
                    title = "Ch 5",
                    source_order = 0L,
                    position = 0L,
                    read = true,
                    bookmarked = false,
                    scanlator = null,
                    bookmark_color = 0L,
                    blacklisted = false,
                    date_fetch = 40L,
                    date_upload = 0L,
                    pages_left = 0L,
                    chapter_number = 5.0,
                    memo = "{}",
                )
                val sync = SourceChapterSync(database, StandardTestDispatcher(testScheduler))

                val result =
                    sync.syncChapters(
                        key = key,
                        chapters =
                            listOf(
                                SourceChapter(path = "/c6", title = "Ch 6", chapterNumber = 6.0),
                                SourceChapter(path = "/new5", title = "Ch 5", chapterNumber = 5.0),
                            ),
                        fetchedAt = 1_000L,
                    )
                val readded = queries.chapterByKey(work_id = workId, path = "/new5").executeAsOne()
                val fresh = queries.chapterByKey(work_id = workId, path = "/c6").executeAsOne()

                assertEquals(ChapterSyncResult(added = listOf("/c6"), removed = listOf("/old5")), result)
                assertTrue(readded.read)
                assertEquals(40L, readded.date_fetch)
                assertEquals(false, fresh.read)
                assertEquals(1_001L, fresh.date_fetch)
                assertEquals(1_000L, workLastUpdate(database))
            }
        }

    @Test
    fun `a failure at any statement leaves the stored chapters as they were`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val chapters =
                listOf(
                    SourceChapter(path = "/new", title = "New", dateUpload = 500L),
                    SourceChapter(path = "/keep", title = "Renamed"),
                )
            val totalStatements =
                withFailingDatabase { driver, database ->
                    seedFailureCase(database)
                    driver.disableFailure()
                    SourceChapterSync(database, dispatcher).syncChapters(key, chapters, 1_000L)
                    driver.writes
                }

            assertTrue(totalStatements > 3)

            for (statement in 1..totalStatements) {
                withFailingDatabase { driver, database ->
                    seedFailureCase(database)
                    driver.disableFailure()
                    val library = LibraryRepository(database, dispatcher)
                    val before = library.fullSnapshot()

                    driver.failAt(statement)
                    val error =
                        try {
                            SourceChapterSync(database, dispatcher).syncChapters(key, chapters, 1_000L)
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

    private fun seedFailureCase(database: TachiDatabase) {
        val queries = database.libraryQueries
        val workId = queries.insertWorkRow(WorkSeed())

        queries.insertChapterRow(workId, ChapterSeed(path = "/keep", sourceOrder = 0L, isRead = true))
        queries.insertChapterRow(workId, ChapterSeed(path = "/gone", sourceOrder = 1L))
        queries.insertHistoryRow(workId = workId, chapterPath = "/gone", lastRead = 10L)
    }

    private fun workLastUpdate(database: TachiDatabase): Long =
        database.libraryQueries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOne()
            .last_update

    private fun seedReadingState(
        queries: LibraryQueries,
        workId: Long,
        path: String,
    ) {
        queries.updateChapterRecord(
            title = "Old",
            source_order = 5L,
            position = 7L,
            read = true,
            bookmarked = true,
            scanlator = null,
            bookmark_color = 4L,
            blacklisted = true,
            date_fetch = 50L,
            date_upload = 0L,
            pages_left = 3L,
            chapter_number = null,
            memo = """{"a":1}""",
            work_id = workId,
            path = path,
        )
    }

    private suspend fun withDatabase(block: suspend (TachiDatabase) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(TachiDatabase(driver))
        }
    }

    private suspend fun <T> withFailingDatabase(block: suspend (FailingDriver, TachiDatabase) -> T): T =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
            FailingDriver(delegate).use { driver -> block(driver, TachiDatabase(driver)) }
        }
}
