package eu.kanade.tachiyomi.core.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterSeed
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.insertChapterRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationEnhancedTracker
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationCustomInfoTest {
    @Test
    fun `moving a work copies custom metadata genres and cover bytes`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sourceCover = WorkCustomCover(byteArrayOf(9, 8, 7))
            val destinationCover = WorkCustomCover(byteArrayOf(1, 2))

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val library = LibraryRepository(database, dispatcher)
                val repository = MigrationRepository(database, dispatcher)
                val sourceId = insertWork(queries, path = "/source", chapter = "/s1")
                val destinationId = insertWork(queries, path = "/dest", chapter = "/d1")

                queries.insertWorkCustomInfo(
                    work_id = sourceId,
                    title = "Custom title",
                    artist = "Custom artist",
                    author = "Custom author",
                    description = "Custom description",
                    status = 2L,
                    genres_overridden = 1L,
                    cover = sourceCover.bytes,
                )
                queries.insertWorkCustomGenre(work_id = sourceId, position = 0, name = "Custom A")
                queries.insertWorkCustomGenre(work_id = sourceId, position = 1, name = "Custom B")
                queries.insertWorkCustomInfo(
                    work_id = destinationId,
                    title = "Old title",
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 0L,
                    cover = destinationCover.bytes,
                )

                val plan = planned(plan(repository = repository, source = "/source", destination = "/dest"))

                assertEquals("Custom title", plan.customInfo?.title)
                assertEquals(listOf("Custom A", "Custom B"), plan.customInfo?.genres)
                assertTrue(plan.hasCustomCover)
                assertTrue(repository.apply(plan).isSuccess)

                val snapshot = library.fullSnapshot()
                val source = snapshot.works.single { it.work.key == WorkKey(1, "/source") }
                val destination = snapshot.works.single { it.work.key == WorkKey(2, "/dest") }
                val custom = destination.customInfo

                assertTrue(!source.work.isFavorite)
                assertEquals("Custom title", source.customInfo?.title)
                assertEquals("Custom title", custom?.title)
                assertEquals("Custom author", custom?.author)
                assertEquals("Custom artist", custom?.artist)
                assertEquals("Custom description", custom?.description)
                assertEquals(2, custom?.status)
                assertEquals(listOf("Custom A", "Custom B"), custom?.genres)
                assertEquals(sourceCover, custom?.cover)
                assertTrue(custom?.hasCover == true)
            }
        }

    @Test
    fun `a source with only a custom cover keeps the destination custom metadata`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val sourceCover = WorkCustomCover(byteArrayOf(4, 5, 6))

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val library = LibraryRepository(database, dispatcher)
                val repository = MigrationRepository(database, dispatcher)
                val sourceId = insertWork(queries, path = "/source", chapter = "/s1")
                val destinationId = insertWork(queries, path = "/dest", chapter = "/d1")

                queries.insertWorkCustomInfo(
                    work_id = sourceId,
                    title = null,
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 0L,
                    cover = sourceCover.bytes,
                )
                queries.insertWorkCustomInfo(
                    work_id = destinationId,
                    title = "Keep title",
                    artist = null,
                    author = null,
                    description = null,
                    status = null,
                    genres_overridden = 1L,
                    cover = null,
                )
                queries.insertWorkCustomGenre(work_id = destinationId, position = 0, name = "Keep genre")

                val plan = planned(plan(repository = repository, source = "/source", destination = "/dest"))

                assertNull(plan.customInfo)
                assertTrue(plan.hasCustomCover)
                assertTrue(repository.apply(plan).isSuccess)

                val custom =
                    library
                        .fullSnapshot()
                        .works
                        .single { it.work.key == WorkKey(2, "/dest") }
                        .customInfo

                assertEquals("Keep title", custom?.title)
                assertEquals(listOf("Keep genre"), custom?.genres)
                assertEquals(sourceCover, custom?.cover)
            }
        }

    @Test
    fun `enhanced tracker rewrites tracking url during migration plan and apply`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val tracker =
                MigrationEnhancedTracker { key ->
                    key == WorkKey(1, "/source") || key == WorkKey(2, "/dest")
                }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries
                val library = LibraryRepository(database, dispatcher)
                val repository = MigrationRepository(database, dispatcher, enhancedTrackers = listOf(tracker))
                val sourceId = insertWork(queries, path = "/source", chapter = "/s1")

                insertWork(queries, path = "/dest", chapter = "/d1")
                queries.insertTracking(
                    work_id = sourceId,
                    sync_id = 7,
                    library_id = 70,
                    media_id = 700,
                    tracking_url = "/source",
                    title = "Tracked",
                    last_chapter_read = 3.0,
                    total_chapters = 10,
                    score = 0.0,
                    status = 1,
                    started_reading_date = 0,
                    finished_reading_date = 0,
                    is_private = false,
                )

                val plan = planned(plan(repository = repository, source = "/source", destination = "/dest"))

                assertEquals("/dest", plan.tracking.single().trackingUrl)
                assertTrue(repository.apply(plan).isSuccess)
                val destination =
                    library
                        .fullSnapshot()
                        .works
                        .single { it.work.key == WorkKey(2, "/dest") }

                assertEquals("/dest", destination.tracking.single().trackingUrl)
            }
        }

    private fun insertWork(
        queries: LibraryQueries,
        path: String,
        chapter: String,
    ): Long {
        val workId =
            queries.insertWorkRow(
                WorkSeed(sourceId = if (path == "/source") 1L else 2L, path = path, title = path),
            )

        queries.insertChapterRow(workId, ChapterSeed(path = chapter, title = "Chapter 1", sourceOrder = 1))

        return workId
    }

    private suspend fun plan(
        repository: MigrationRepository,
        source: String,
        destination: String,
    ): MigrationPlanOutcome =
        repository.plan(
            source = WorkKey(1, source),
            destination = WorkKey(2, destination),
            mode = MigrationMode.MOVE,
            now = 1000,
        )

    private fun planned(outcome: MigrationPlanOutcome): MigrationPlan {
        assertTrue(outcome is MigrationPlanOutcome.Planned)

        return (outcome as MigrationPlanOutcome.Planned).plan
    }
}
