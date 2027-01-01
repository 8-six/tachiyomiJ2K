package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.ChapterRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationDestination
import eu.kanade.tachiyomi.domain.migration.MigrationDownload
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationPlanner
import eu.kanade.tachiyomi.domain.migration.MigrationPlanningResult
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationSource
import eu.kanade.tachiyomi.domain.migration.MigrationTracking
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.sql.SQLException

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationApplyTest {
    @Test
    fun `moving a work copies chapters history categories tracking and downloads`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val repository = MigrationRepository(TachiDatabase(driver), dispatcher)

                library.restore(seedState(kind = MediaKind.MANGA))
                val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.MOVE, now = 900)

                val report = repository.apply(plan).getOrThrow()
                val state = library.fullSnapshot()
                val source = state.works.single { it.work.key == WorkKey(1, "/source") }
                val destination = state.works.single { it.work.key == WorkKey(2, "/dest") }

                assertEquals(2, report.writtenChapters)
                assertEquals(1, report.linkedCategories)
                assertEquals(1, report.writtenTracking)
                assertEquals(
                    listOf(MigrationDownload(sourceChapterPath = "/s1", targetChapterPath = "/d1")),
                    report.downloads,
                )
                assertTrue(!source.work.isFavorite)
                assertTrue(destination.work.isFavorite)
                assertEquals(MediaKind.MANGA, destination.work.kind)
                assertEquals("Ana", destination.metadata.author)
                assertEquals(42L, destination.metadata.dateAdded)
                assertEquals(listOf(CategoryKey(MediaKind.MANGA, "Lidos")), destination.categoryKeys)
                val first = destination.chapters.single { it.path == "/d1" }

                assertEquals(ReadingPosition.Page(5), first.position)
                assertTrue(first.isRead)
                assertTrue(first.isBookmarked)
                assertEquals(HistoryRecord("/d1", lastRead = 300, readDuration = 60), destination.history.single())
                assertEquals(1, destination.tracking.single().syncId)
            }
        }

    @Test
    fun `copy keeps the source favorite and uses the current date`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val repository = MigrationRepository(TachiDatabase(driver), dispatcher)

                library.restore(seedState(kind = MediaKind.MANGA))
                val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.COPY, now = 900)

                assertTrue(repository.apply(plan).isSuccess)

                val state = library.fullSnapshot()
                val source = state.works.single { it.work.key == WorkKey(1, "/source") }
                val destination = state.works.single { it.work.key == WorkKey(2, "/dest") }

                assertTrue(source.work.isFavorite)
                assertTrue(destination.work.isFavorite)
                assertEquals(900L, destination.metadata.dateAdded)
            }
        }

    @Test
    fun `a novel plan applies with text positions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val repository = MigrationRepository(TachiDatabase(driver), dispatcher)

                library.restore(seedState(kind = MediaKind.NOVEL))
                val plan = planFor(kind = MediaKind.NOVEL, mode = MigrationMode.MOVE, now = 900)

                assertTrue(repository.apply(plan).isSuccess)

                val destination =
                    library.fullSnapshot().works.single { it.work.key == WorkKey(2, "/dest") }

                assertEquals(MediaKind.NOVEL, destination.work.kind)
                assertEquals(ReadingPosition.Text(5), destination.chapters.single { it.path == "/d1" }.position)
            }
        }

    @Test
    fun `reapplying the plan keeps the snapshot identical`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val repository = MigrationRepository(TachiDatabase(driver), dispatcher)

                library.restore(seedState(kind = MediaKind.MANGA))
                val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.MOVE, now = 900)

                assertTrue(repository.apply(plan).isSuccess)
                val first = library.fullSnapshot()

                assertTrue(repository.apply(plan).isSuccess)

                assertEquals(first, library.fullSnapshot())
            }
        }

    @Test
    fun `a destination stored with another format is rejected without changes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                FailingDriver(delegate).use { driver ->
                    val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                    val database = TachiDatabase(driver)
                    val repository = MigrationRepository(database, dispatcher)

                    library.restore(seedState(kind = MediaKind.MANGA))
                    library.restore(
                        LibraryState(
                            works =
                                listOf(
                                    WorkRecord(
                                        work =
                                            Work(
                                                key = WorkKey(2, "/dest"),
                                                title = "Obra",
                                                kind = MediaKind.NOVEL,
                                                isFavorite = true,
                                            ),
                                    ),
                                ),
                        ),
                    )
                    val before = library.fullSnapshot()
                    val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.MOVE, now = 900)

                    driver.disableFailure()

                    val result = repository.apply(plan)

                    assertInstanceOf(MigrationPlanRejectedException::class.java, result.exceptionOrNull())
                    assertEquals(before, library.fullSnapshot())
                }
            }
        }

    @Test
    fun `a chapter keeps its bookmark color and its place out of the list in the new source`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val library = LibraryRepository(TachiDatabase(driver), dispatcher)
                val seed = seedState(kind = MediaKind.MANGA)
                val marked =
                    ChapterRecord(
                        path = "/s1",
                        title = "Chapter 1",
                        isBookmarked = true,
                        bookmarkColor = 7,
                        isBlacklisted = true,
                        dateFetch = 500,
                    )

                library
                    .restore(seed.copy(works = seed.works.map { work -> work.copy(chapterDetails = listOf(marked)) }))

                val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.COPY, now = 900)

                assertTrue(MigrationRepository(TachiDatabase(driver), dispatcher).apply(plan).isSuccess)

                val queries = TachiDatabase(driver).libraryQueries
                val destination = queries.workByKey(2, "/dest").executeAsOne()
                val copied = queries.chapterByKey(destination.id, "/d1").executeAsOne()

                assertEquals(7, copied.bookmark_color)
                assertTrue(copied.blacklisted)
                assertEquals(500, copied.date_fetch)
            }
        }

    @Test
    fun `failure on any write rolls back the whole plan`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val seed = seedState(kind = MediaKind.MANGA)
            val plan = planFor(kind = MediaKind.MANGA, mode = MigrationMode.MOVE, now = 900)
            val totalWrites =
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                    FailingDriver(delegate).use { driver ->
                        val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                        library.restore(seed)
                        driver.disableFailure()
                        assertTrue(MigrationRepository(TachiDatabase(driver), dispatcher).apply(plan).isSuccess)

                        driver.writes
                    }
                }

            assertTrue(totalWrites > 0)

            for (writeNumber in 1..totalWrites) {
                JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { delegate ->
                    FailingDriver(delegate).use { driver ->
                        val library = LibraryRepository(TachiDatabase(driver), dispatcher)

                        library.restore(seed)
                        val before = library.fullSnapshot()

                        driver.failAt(writeNumber)

                        val result = MigrationRepository(TachiDatabase(driver), dispatcher).apply(plan)

                        assertInstanceOf(SQLException::class.java, result.exceptionOrNull())
                        assertTrue(result.isFailure, "write $writeNumber must fail")
                        assertEquals(before, library.fullSnapshot(), "write $writeNumber left data")
                    }
                }
            }
        }

    private fun planFor(
        kind: MediaKind,
        mode: MigrationMode,
        now: Long,
    ): MigrationPlan =
        assertInstanceOf(
            MigrationPlanningResult.Planned::class.java,
            MigrationPlanner.plan(
                source = sourceFor(kind),
                destination = destinationFor(kind),
                mode = mode,
                now = now,
            ),
        ).plan

    private fun sourceFor(kind: MediaKind): MigrationSource =
        MigrationSource(
            work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = kind, isFavorite = true),
            author = "Ana",
            dateAdded = 42,
            chapters =
                listOf(
                    chapter(
                        path = "/s1",
                        title = "Chapter 1",
                        order = 1,
                        position = 5,
                        isRead = true,
                        isBookmarked = true,
                        kind = kind,
                    ),
                    chapter(
                        path = "/s2",
                        title = "Chapter 2",
                        order = 2,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
            categories = listOf("Lidos"),
            history = listOf(MigrationReadHistory(chapterPath = "/s1", lastRead = 300, readDuration = 60)),
            tracking =
                listOf(
                    MigrationTracking(
                        syncId = 1,
                        libraryId = 10,
                        mediaId = 20,
                        lastChapterRead = 1f,
                    ),
                ),
            downloadedChapterPaths = setOf("/s1"),
        )

    private fun destinationFor(kind: MediaKind): MigrationDestination =
        MigrationDestination(
            candidate =
                MigrationCandidate(
                    key = WorkKey(2, "/dest"),
                    title = "Obra",
                    author = "Ana",
                    kind = kind,
                    chapterCount = 2,
                ),
            chapters =
                listOf(
                    chapter(
                        path = "/d1",
                        title = "Capítulo 1",
                        order = 1,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                    chapter(
                        path = "/d2",
                        title = "Capítulo 2",
                        order = 2,
                        position = 0,
                        isRead = false,
                        isBookmarked = false,
                        kind = kind,
                    ),
                ),
        )

    private fun seedState(kind: MediaKind): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Lidos", kind = kind, order = 1)),
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = WorkKey(1, "/source"), title = "Obra", kind = kind, isFavorite = true),
                        metadata = WorkMetadata(author = "Ana", dateAdded = 42),
                        categoryKeys = listOf(CategoryKey(kind, "Lidos")),
                        chapters =
                            listOf(
                                chapter(
                                    path = "/s1",
                                    title = "Chapter 1",
                                    order = 1,
                                    position = 5,
                                    isRead = true,
                                    isBookmarked = true,
                                    kind = kind,
                                ),
                                chapter(
                                    path = "/s2",
                                    title = "Chapter 2",
                                    order = 2,
                                    position = 0,
                                    isRead = false,
                                    isBookmarked = false,
                                    kind = kind,
                                ),
                            ),
                        history = listOf(HistoryRecord(chapterPath = "/s1", lastRead = 300, readDuration = 60)),
                        tracking =
                            listOf(
                                TrackingRecord(
                                    syncId = 1,
                                    libraryId = 10,
                                    mediaId = 20,
                                    lastChapterRead = 1f,
                                ),
                            ),
                    ),
                ),
        )

    // Test fixture needs every Chapter field visible at the call site.
    @Suppress("LongParameterList")
    private fun chapter(
        path: String,
        title: String,
        order: Long,
        position: Long,
        isRead: Boolean,
        isBookmarked: Boolean,
        kind: MediaKind,
    ): Chapter =
        Chapter(
            path = path,
            title = title,
            sourceOrder = order,
            position =
                when (kind) {
                    MediaKind.MANGA -> ReadingPosition.Page(position)
                    MediaKind.NOVEL -> ReadingPosition.Text(position)
                },
            isRead = isRead,
            isBookmarked = isBookmarked,
        )
}
