package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.Executors

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryEntriesStreamTest {
    @Test
    fun `stream emits final state after chapter genre history category and tracking changes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val seeded = seedStreamLibrary(database)
                val library =
                    LibraryRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        sourceProvider = { sourceId -> LibrarySource(name = "Source $sourceId") },
                        downloadedChapters = { 0 },
                    )
                val emissions = mutableListOf<List<LibraryEntry>>()

                backgroundScope.launch {
                    library.getLibraryEntriesStream().collect { entries -> emissions += entries }
                }

                testScheduler.runCurrent()
                assertEquals(1, emissions.size)
                assertEquals(1, emissions.single().single().unreadCount)
                verifyChapterMutation(
                    scheduler = testScheduler,
                    library = library,
                    emissions = emissions,
                    key = seeded.key,
                )
                verifyGenreMutation(
                    scheduler = testScheduler,
                    queries = database.libraryQueries,
                    workId = seeded.workId,
                    emissions = emissions,
                )
                verifyHistoryMutation(
                    scheduler = testScheduler,
                    queries = database.libraryQueries,
                    workId = seeded.workId,
                    emissions = emissions,
                )
                verifyCategoryMutation(
                    scheduler = testScheduler,
                    queries = database.libraryQueries,
                    workId = seeded.workId,
                    emissions = emissions,
                )
                verifyTrackingMutation(
                    scheduler = testScheduler,
                    queries = database.libraryQueries,
                    workId = seeded.workId,
                    emissions = emissions,
                )
                verifyNonFavoriteMutation(
                    scheduler = testScheduler,
                    library = library,
                    emissions = emissions,
                    key = seeded.otherKey,
                )
            }
        }

    @Test
    fun `stream reads entries on the repository IO dispatcher instead of the collector dispatcher`() =
        runTest {
            val collectorThread = "library-collector"
            val ioThread = "library-io"
            val workThreads = mutableListOf<String>()

            Executors
                .newSingleThreadExecutor { task -> Thread(task, collectorThread) }
                .asCoroutineDispatcher()
                .use { collector ->
                    Executors
                        .newSingleThreadExecutor { task -> Thread(task, ioThread) }
                        .asCoroutineDispatcher()
                        .use { io ->
                            QueryCountingDriver(
                                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema),
                                onQuery = { workThreads += Thread.currentThread().name.substringBefore(' ') },
                            ).use { driver ->
                                val database = TachiDatabase(driver)
                                val queries = database.libraryQueries
                                val workId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work"))

                                queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch1"))
                                val library =
                                    LibraryRepository(
                                        database = database,
                                        ioDispatcher = io,
                                        sourceProvider = {
                                            workThreads += Thread.currentThread().name.substringBefore(' ')
                                            LibrarySource(name = "Source")
                                        },
                                        downloadedChapters = {
                                            workThreads += Thread.currentThread().name.substringBefore(' ')
                                            2
                                        },
                                    )

                                workThreads.clear()
                                val entries =
                                    withContext(collector) {
                                        assertEquals(
                                            collectorThread,
                                            Thread.currentThread().name.substringBefore(' '),
                                        )
                                        library.getLibraryEntriesStream().first()
                                    }

                                assertTrue(workThreads.isNotEmpty())
                                assertTrue(workThreads.all { name -> name == ioThread }, "work threads: $workThreads")
                                val entry = entries.single()

                                assertEquals(2, entry.details.activity.downloadedChapters)
                            }
                        }
                }
        }

    @Test
    fun `writes within the gap are read together, after it`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val seeded = seedStreamLibrary(database)
                val library =
                    LibraryRepository(
                        database = database,
                        ioDispatcher = dispatcher,
                        sourceProvider = { LibrarySource(name = "Source") },
                        downloadedChapters = { 0 },
                        reloadGapMillis = 500L,
                    )
                val emissions = mutableListOf<List<LibraryEntry>>()

                backgroundScope.launch {
                    library.getLibraryEntriesStream().collect { entries -> emissions += entries }
                }

                testScheduler.runCurrent()
                queries.insertChapterRow(workId = seeded.workId, seed = ChapterSeed(path = "/ch2"))
                testScheduler.runCurrent()
                queries.insertChapterRow(workId = seeded.workId, seed = ChapterSeed(path = "/ch3"))
                testScheduler.runCurrent()
                val within = emissions.size

                testScheduler.advanceTimeBy(501L)
                testScheduler.runCurrent()

                val sizes = emissions.map { entries -> entries.single().chapterCount() }

                assertEquals(1, within)
                assertEquals(listOf(1, 3), sizes)
            }
        }

    private fun LibraryEntry.chapterCount(): Int = chapters.size

    @Test
    fun `stream executes a constant number of queries per emission`() =
        runTest {
            val measurements =
                listOf(1 to 1, 25 to 4).map { (works, chapters) ->
                    measureStreamQueries(scope = this, works = works, chapters = chapters)
                }

            assertTrue(measurements.all { (initial, mutation) -> initial == 9 && mutation == 9 })
        }

    private fun seedStreamLibrary(database: TachiDatabase): SeededStream {
        val queries = database.libraryQueries
        val workId = queries.insertWorkRow(WorkSeed(sourceId = 7L, path = "/work", title = "Work"))

        queries.insertChapterRow(workId = workId, seed = ChapterSeed(path = "/ch1"))
        val otherId =
            queries.insertWorkRow(
                WorkSeed(sourceId = 8L, path = "/other", title = "Other", isFavorite = false),
            )

        queries.insertChapterRow(workId = otherId, seed = ChapterSeed(path = "/other-ch"))

        return SeededStream(
            workId = workId,
            key = WorkKey(sourceId = 7L, path = "/work"),
            otherKey = WorkKey(sourceId = 8L, path = "/other"),
        )
    }

    private suspend fun verifyChapterMutation(
        scheduler: TestCoroutineScheduler,
        library: LibraryRepository,
        emissions: MutableList<List<LibraryEntry>>,
        key: WorkKey,
    ) {
        assertTrue(library.setChapterRead(key = key, chapterPath = "/ch1", read = true))
        scheduler.runCurrent()
        assertEquals(2, emissions.size)
        val entry = emissions.last().single()

        assertEquals(0, entry.unreadCount)
        assertTrue(entry.chapters.single().isRead)
    }

    private fun verifyGenreMutation(
        scheduler: TestCoroutineScheduler,
        queries: LibraryQueries,
        workId: Long,
        emissions: MutableList<List<LibraryEntry>>,
    ) {
        queries.insertGenreRow(workId = workId, position = 0L, name = "Action")
        scheduler.runCurrent()
        assertEquals(3, emissions.size)
        val entry = emissions.last().single()

        assertEquals(listOf("Action"), entry.details.content.tags)
    }

    private fun verifyHistoryMutation(
        scheduler: TestCoroutineScheduler,
        queries: LibraryQueries,
        workId: Long,
        emissions: MutableList<List<LibraryEntry>>,
    ) {
        queries.insertHistoryRow(workId = workId, chapterPath = "/ch1", lastRead = 999L)
        scheduler.runCurrent()
        assertEquals(4, emissions.size)
        val entry = emissions.last().single()

        assertEquals(999L, entry.details.activity.lastReadAt)
    }

    private fun verifyCategoryMutation(
        scheduler: TestCoroutineScheduler,
        queries: LibraryQueries,
        workId: Long,
        emissions: MutableList<List<LibraryEntry>>,
    ) {
        val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

        scheduler.runCurrent()
        assertEquals(4, emissions.size)
        queries.attachCategory(workId = workId, categoryId = categoryId)
        scheduler.runCurrent()
        assertEquals(5, emissions.size)
        val entry = emissions.last().single()

        assertEquals("Reading", entry.details.category?.name)
    }

    private fun verifyTrackingMutation(
        scheduler: TestCoroutineScheduler,
        queries: LibraryQueries,
        workId: Long,
        emissions: MutableList<List<LibraryEntry>>,
    ) {
        queries.insertTrackingRow(workId = workId, syncId = 2L, status = 1L, score = 8.5)
        scheduler.runCurrent()
        assertEquals(6, emissions.size)
        val entry = emissions.last().single()

        assertEquals(1, entry.totalChapters)
        assertEquals(1, entry.readCount)
        assertEquals(listOf("Action"), entry.details.content.tags)
        assertEquals(999L, entry.details.activity.lastReadAt)
        assertEquals("Reading", entry.details.category?.name)
        assertEquals(setOf(2L), entry.details.activity.tracking.trackedBy)
        assertEquals(TrackingStatus.READING, entry.details.activity.tracking.status)
        assertEquals(0.85f, entry.details.activity.tracking.score)
    }

    private suspend fun verifyNonFavoriteMutation(
        scheduler: TestCoroutineScheduler,
        library: LibraryRepository,
        emissions: MutableList<List<LibraryEntry>>,
        key: WorkKey,
    ) {
        val emissionsBefore = emissions.size

        assertTrue(library.setChapterRead(key = key, chapterPath = "/other-ch", read = true))
        scheduler.runCurrent()
        assertEquals(emissionsBefore, emissions.size)
    }

    private suspend fun measureStreamQueries(
        scope: TestScope,
        works: Int,
        chapters: Int,
    ): Pair<Int, Int> =
        QueryCountingDriver(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)).use { driver ->
            val database = TachiDatabase(driver)
            val queries = database.libraryQueries

            seedWorks(queries = queries, works = works, chapters = chapters)
            val library =
                LibraryRepository(
                    database = database,
                    ioDispatcher = StandardTestDispatcher(scope.testScheduler),
                    sourceProvider = { LibrarySource(name = "Source") },
                    downloadedChapters = { 0 },
                )
            val emissions = mutableListOf<List<LibraryEntry>>()

            driver.queryCount = 0
            val job =
                scope.backgroundScope.launch {
                    library.getLibraryEntriesStream().collect { entries -> emissions += entries }
                }

            scope.testScheduler.runCurrent()
            val initialQueries = driver.queryCount

            assertEquals(1, emissions.size)
            assertEquals(works, emissions.single().size)
            assertEquals(works * chapters, emissions.single().sumOf { entry -> entry.totalChapters })

            driver.queryCount = 0
            queries.saveProgress(position = 1L, read = true, work_id = 1L, path = "/chapter-0")
            scope.testScheduler.runCurrent()
            val mutationQueries = driver.queryCount

            assertEquals(2, emissions.size)
            assertEquals(works * chapters, emissions.last().sumOf { entry -> entry.totalChapters })
            job.cancel()

            initialQueries to mutationQueries
        }

    private fun seedWorks(
        queries: LibraryQueries,
        works: Int,
        chapters: Int,
    ) {
        queries.transaction {
            repeat(works) { workIndex ->
                val workId =
                    queries.insertWorkRow(
                        WorkSeed(
                            sourceId = 1L,
                            path = "/work-$workIndex",
                            title = "Work $workIndex",
                        ),
                    )

                repeat(chapters) { chapterIndex ->
                    queries.insertChapterRow(
                        workId = workId,
                        seed =
                            ChapterSeed(
                                path = "/chapter-$chapterIndex",
                                sourceOrder = chapterIndex.toLong(),
                            ),
                    )
                }
            }
        }
    }

    private data class SeededStream(
        val workId: Long,
        val key: WorkKey,
        val otherKey: WorkKey,
    )

    private class QueryCountingDriver(
        private val delegate: SqlDriver,
        private val onQuery: () -> Unit = {},
    ) : SqlDriver by delegate {
        var queryCount: Int = 0

        override fun <R> executeQuery(
            identifier: Int?,
            sql: String,
            mapper: (SqlCursor) -> QueryResult<R>,
            parameters: Int,
            binders: (SqlPreparedStatement.() -> Unit)?,
        ): QueryResult<R> {
            queryCount += 1
            onQuery()

            return delegate.executeQuery(
                identifier = identifier,
                sql = sql,
                mapper = mapper,
                parameters = parameters,
                binders = binders,
            )
        }
    }
}
