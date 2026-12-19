package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryStatisticsQueriesTest {
    private val mangaKey = WorkKey(sourceId = 1L, path = "/one")
    private val localKey = WorkKey(sourceId = 0L, path = "/local")
    private val strayKey = WorkKey(sourceId = 3L, path = "/stray")

    @Test
    fun `empty library has zero totals and no distributions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            withDatabase { database ->
                val repository = StatisticsRepository(database, dispatcher)

                assertEquals(LibraryOverview(), repository.getLibraryOverview())
                assertEquals(emptyList<StatisticsCount<Int>>(), repository.getStatusCounts())
                assertEquals(emptyList<TrackerStatistics>(), repository.getTrackerStatistics())
                assertEquals(emptyList<ReadingDay>(), repository.getReadingDays(since = 0L, zone = ZoneOffset.UTC))
            }
        }

    @Test
    fun `overview counts only library works`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            withDatabase { database ->
                seed(database, dispatcher)
                val overview = StatisticsRepository(database, dispatcher).getLibraryOverview()

                assertEquals(
                    LibraryOverview(
                        works = 2,
                        localWorks = 1,
                        chapters = 3,
                        readChapters = 2,
                        trackedWorks = 2,
                        sources = 2,
                        readDuration = 90_000,
                    ),
                    overview,
                )
            }
        }

    @Test
    fun `distributions group library works by status source kind and tracker`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)

            withDatabase { database ->
                seed(database, dispatcher)
                val repository = StatisticsRepository(database, dispatcher)

                assertEquals(
                    listOf(StatisticsCount(value = 1, works = 1L), StatisticsCount(value = 2, works = 1L)),
                    repository.getStatusCounts(),
                )
                assertEquals(
                    listOf(StatisticsCount(value = 0L, works = 1L), StatisticsCount(value = 1L, works = 1L)),
                    repository.getSourceCounts(),
                )
                assertEquals(
                    listOf(StatisticsCount(value = MediaKind.MANGA, works = 1L), StatisticsCount(MediaKind.NOVEL, 1L)),
                    repository.getKindCounts(),
                )
                assertEquals(
                    listOf(
                        TrackerStatistics(syncId = 1, works = 2L, meanScore = 7.0),
                        TrackerStatistics(syncId = 2, works = 1L, meanScore = null),
                    ),
                    repository.getTrackerStatistics(),
                )
            }
        }

    @Test
    fun `reading days bucket history by local day from the start time`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val zone = ZoneId.of("America/Sao_Paulo")

            withDatabase { database ->
                seed(database, dispatcher)
                val days = StatisticsRepository(database, dispatcher).getReadingDays(since = DAY_ONE, zone = zone)

                // 02:00 UTC on Jan 2 is still Jan 1 in São Paulo (UTC-3).
                assertEquals(
                    listOf(
                        ReadingDay(day = LocalDate.of(2026, 1, 1), chapters = 2, readDuration = 70_000L),
                        ReadingDay(day = LocalDate.of(2026, 1, 3), chapters = 1, readDuration = 20_000L),
                    ),
                    days,
                )
                assertEquals(
                    listOf(ReadingDay(day = LocalDate.of(2026, 1, 3), chapters = 1, readDuration = 20_000L)),
                    StatisticsRepository(database, dispatcher).getReadingDays(since = DAY_THREE, zone = zone),
                )
            }
        }

    private inline fun withDatabase(block: (TachiDatabase) -> Unit) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            block(TachiDatabase(driver))
        }
    }

    private suspend fun seed(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
    ) {
        val queries = database.libraryQueries
        val chapters = ChapterRepository(database, dispatcher)
        val history = HistoryRepository(database, dispatcher)
        val tracking = TrackingRepository(database, dispatcher)

        queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/one", status = 1L))
        queries.insertWorkRow(WorkSeed(sourceId = 0L, path = "/local", kind = MediaKind.NOVEL, status = 2L))
        queries.insertWorkRow(WorkSeed(sourceId = 3L, path = "/stray", isFavorite = false, status = 1L))
        chapters.saveChapters(
            key = mangaKey,
            chapters =
                listOf(
                    ChapterRecord(path = "/c1", title = "One", isRead = true, sourceOrder = 1L),
                    ChapterRecord(path = "/c2", title = "Two", sourceOrder = 2L),
                ),
        )
        chapters.saveChapter(key = localKey, chapter = ChapterRecord(path = "/n1", title = "N1", isRead = true))
        chapters.saveChapter(key = strayKey, chapter = ChapterRecord(path = "/s1", title = "S1", isRead = true))
        history.saveHistory(mangaKey, HistoryRecord(chapterPath = "/c1", lastRead = DAY_ONE, readDuration = 30_000L))
        history.saveHistory(
            key = localKey,
            record = HistoryRecord(chapterPath = "/n1", lastRead = DAY_ONE + LATE_EVENING, readDuration = 40_000L),
        )
        history.saveHistory(strayKey, HistoryRecord(chapterPath = "/s1", lastRead = DAY_THREE, readDuration = 20_000L))
        tracking.saveTracking(mangaKey, TrackingRecord(syncId = 1, libraryId = 1L, mediaId = 1L, score = 6f))
        tracking.saveTracking(mangaKey, TrackingRecord(syncId = 2, libraryId = 1L, mediaId = 2L))
        tracking.saveTracking(localKey, TrackingRecord(syncId = 1, libraryId = 1L, mediaId = 3L, score = 8f))
        tracking.saveTracking(strayKey, TrackingRecord(syncId = 1, libraryId = 1L, mediaId = 4L, score = 1f))
    }

    private companion object {
        // 2026-01-01T12:00Z; 14 hours later is 02:00Z on Jan 2, still Jan 1 in UTC-3.
        const val DAY_ONE = 1_767_268_800_000L
        const val LATE_EVENING = 14L * 60 * 60 * 1000
        const val DAY_THREE = DAY_ONE + 2L * 24 * 60 * 60 * 1000
    }
}
