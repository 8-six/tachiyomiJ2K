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

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsRepositoryTest {
    @Test
    fun `statistics count works chapters history tracking highlights and merged members`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val novelKey = WorkKey(sourceId = 2L, path = "/two")

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val repository = StatisticsRepository(database, dispatcher)
                val empty = repository.getStatistics()

                assertEquals(0L, empty.works)
                assertEquals(0L, empty.chapters)
                assertEquals(0L, empty.readDuration)

                seedStatistics(database, dispatcher, novelKey)

                val statistics = repository.getStatistics()

                assertEquals(2L, statistics.works)
                assertEquals(1L, statistics.libraryWorks)
                assertEquals(1L, statistics.categories)
                assertEquals(3L, statistics.chapters)
                assertEquals(1L, statistics.readChapters)
                assertEquals(2L, statistics.unreadChapters)
                assertEquals(1L, statistics.bookmarkedChapters)
                assertEquals(2L, statistics.historyEntries)
                assertEquals(100L, statistics.readDuration)
                assertEquals(1L, statistics.trackedWorks)
                assertEquals(1L, statistics.highlights)
                assertEquals(1L, statistics.mergedWorks)

                ChapterRepository(database, dispatcher).deleteChapter(novelKey, "/n1")

                assertEquals(2L, repository.getStatistics().chapters)
            }
        }

    private suspend fun seedStatistics(
        database: TachiDatabase,
        dispatcher: CoroutineDispatcher,
        novelKey: WorkKey,
    ) {
        val queries = database.libraryQueries
        val mangaKey = WorkKey(sourceId = 1L, path = "/one")

        queries.insertWorkRow(WorkSeed(sourceId = 1L, path = "/one", isFavorite = true))
        queries.insertWorkRow(WorkSeed(sourceId = 2L, path = "/two", isFavorite = false, kind = MediaKind.NOVEL))
        queries.insertCategoryRow(name = "Reading", kind = MediaKind.MANGA)
        ChapterRepository(database, dispatcher).saveChapters(
            key = mangaKey,
            chapters =
                listOf(
                    ChapterRecord(path = "/ch1", title = "One", isRead = true, isBookmarked = true, sourceOrder = 1L),
                    ChapterRecord(path = "/ch2", title = "Two", sourceOrder = 2L),
                ),
        )
        ChapterRepository(database, dispatcher).saveChapter(
            key = novelKey,
            chapter = ChapterRecord(path = "/n1", title = "Novel 1"),
        )
        HistoryRepository(database, dispatcher).saveHistory(
            key = mangaKey,
            record = HistoryRecord(chapterPath = "/ch1", lastRead = 100L, readDuration = 30L),
        )
        HistoryRepository(database, dispatcher).saveHistory(
            key = novelKey,
            record = HistoryRecord(chapterPath = "/n1", lastRead = 200L, readDuration = 70L),
        )
        TrackingRepository(database, dispatcher).saveTracking(
            key = mangaKey,
            record = TrackingRecord(syncId = 1, libraryId = 1L, mediaId = 2L, status = 1),
        )
        HighlightRepository(database, dispatcher).addHighlight(
            HighlightRecord(
                workKey = novelKey,
                chapterPath = "/n1",
                start = 0,
                end = 1,
                text = "a",
            ),
        )
        MergeRepository(database, dispatcher).saveMember(
            mergeKey = novelKey,
            member = MergedMemberRecord(memberKey = mangaKey),
        )
    }
}
