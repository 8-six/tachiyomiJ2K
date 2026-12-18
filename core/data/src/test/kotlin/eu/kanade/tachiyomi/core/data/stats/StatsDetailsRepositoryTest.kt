package eu.kanade.tachiyomi.core.data.stats

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterSeed
import eu.kanade.tachiyomi.core.data.WorkSeed
import eu.kanade.tachiyomi.core.data.attachCategory
import eu.kanade.tachiyomi.core.data.insertCategoryRow
import eu.kanade.tachiyomi.core.data.insertChapterRow
import eu.kanade.tachiyomi.core.data.insertGenreRow
import eu.kanade.tachiyomi.core.data.insertHistoryRow
import eu.kanade.tachiyomi.core.data.insertTrackingRow
import eu.kanade.tachiyomi.core.data.insertWorkRow
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StatsDetailsRepositoryTest {
    @Test
    fun `library works carry their edits, counts, reading, categories and scores`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val repository = StatsDetailsRepository(database, StandardTestDispatcher(testScheduler))
                val (readId, newId) = seed(database.libraryQueries)

                val works = repository.getWorks().associateBy { it.id }
                val read = works.getValue(readId)
                val fresh = works.getValue(newId)

                assertEquals(setOf(readId, newId), works.keys)
                assertEquals("Edited", read.title)
                assertEquals(2, read.status)
                assertEquals(listOf("Custom"), read.genres)
                assertEquals(2, read.chapters)
                assertEquals(1, read.readChapters)
                assertEquals(50L, read.readDuration)
                assertEquals(100L, read.firstReadAt)
                assertEquals(listOf("Reading"), read.categories.map { it.name })
                assertEquals(listOf(StatsTrack(syncId = 1, score = 7.5)), read.tracks)
                assertEquals(listOf("Drama"), fresh.genres)
                assertEquals(MediaKind.NOVEL, fresh.kind)
                // History without a read chapter is no start, as J2K.
                assertNull(fresh.firstReadAt)
                assertEquals(0, fresh.chapters)
            }
        }

    @Test
    fun `reading in a period sums each work's chapters, outside the library too, longest first`() =
        runTest {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val repository = StatsDetailsRepository(database, StandardTestDispatcher(testScheduler))
                val (readId, newId) = seed(database.libraryQueries)
                val queries = database.libraryQueries
                val outsideId = queries.insertWorkRow(WorkSeed(path = "/out", title = "Outside", isFavorite = false))

                queries.insertHistoryRow(workId = outsideId, chapterPath = "/o1", lastRead = 150L, readDuration = 90L)

                val period = repository.getReadingBetween(start = 100L, end = 200L)

                assertEquals(listOf(outsideId, readId), period.map { it.id })
                assertEquals(
                    StatsPeriodWork(
                        id = readId,
                        title = "Edited",
                        sourceId = 1L,
                        path = "/read",
                        readDuration = 50L,
                        chapters = 2,
                    ),
                    period[1],
                )
                assertEquals(emptyList<StatsPeriodWork>(), repository.getReadingBetween(start = 0L, end = 100L))
                assertEquals(listOf(newId), repository.getReadingBetween(start = 200L, end = 400L).map { it.id })
            }
        }

    private fun seed(queries: LibraryQueries): Pair<Long, Long> {
        val readId = queries.insertWorkRow(WorkSeed(path = "/read", title = "Source title", status = 1L))
        val newId = queries.insertWorkRow(WorkSeed(path = "/new", title = "New", kind = MediaKind.NOVEL))
        val categoryId = queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)

        queries.insertChapterRow(readId, ChapterSeed(path = "/c1", isRead = true))
        queries.insertChapterRow(readId, ChapterSeed(path = "/c2", sourceOrder = 2L))
        queries.insertHistoryRow(workId = readId, chapterPath = "/c1", lastRead = 100L, readDuration = 30L)
        queries.insertHistoryRow(workId = readId, chapterPath = "/c2", lastRead = 180L, readDuration = 20L)
        queries.insertHistoryRow(workId = newId, chapterPath = "/n1", lastRead = 300L, readDuration = 5L)
        queries.insertGenreRow(workId = readId, position = 0L, name = "Source genre")
        queries.insertGenreRow(workId = newId, position = 0L, name = "Drama")
        queries.insertWorkCustomInfo(
            work_id = readId,
            title = "Edited",
            artist = null,
            author = null,
            description = null,
            status = 2L,
            genres_overridden = 1L,
            cover = null,
        )
        queries.insertWorkCustomGenre(work_id = readId, position = 0L, name = "Custom")
        queries.attachCategory(workId = readId, categoryId = categoryId)
        queries.insertTrackingRow(workId = readId, syncId = 1L, score = 7.5)

        return readId to newId
    }
}
