package eu.kanade.tachiyomi.feature.more.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.StatisticsRepository
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val key = WorkKey(sourceId = 5L, path = "/one")

    @Test
    fun `an empty library shows the empty state with seven zero days`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val viewModel = viewModel(TachiDatabase(driver))

                advanceUntilIdle()
                val state = viewModel.state.value

                assertTrue(state.isEmpty)
                assertEquals(STATS_DAYS, state.days.size)
                assertEquals(LocalDate.of(2026, 1, 7), state.days.last().day)
                assertTrue(state.days.all { day -> day.chapters == 0 })
            }
        }

    @Test
    fun `library data gets source and tracker names and falls back to ids`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                seed(database)
                val viewModel = viewModel(database)

                advanceUntilIdle()
                val state = viewModel.state.value

                assertFalse(state.isLoading)
                assertFalse(state.isEmpty)
                assertEquals(1L, state.overview.works)
                assertEquals(4L, state.downloadedChapters)
                assertEquals(listOf(StatsSlice(StatsLabel.Status(1), 1L)), state.statuses)
                assertEquals(listOf(StatsSlice(StatsLabel.Kind(MediaKind.MANGA), 1L)), state.kinds)
                assertEquals(listOf(StatsSlice(StatsLabel.Named("Bato"), 1L)), state.sources)
                assertEquals(
                    listOf(
                        StatsSlice(StatsLabel.Named("AniList"), 1L, meanScore = 80.0),
                        StatsSlice(StatsLabel.Named("9"), 1L, meanScore = null),
                    ),
                    state.trackers,
                )
                assertEquals(1, state.days.single { day -> day.day == LocalDate.of(2026, 1, 6) }.chapters)
            }
        }

    @Test
    fun `a failed load shows the error and retry loads again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)

                driver.execute(identifier = null, sql = "ALTER TABLE history RENAME TO history_hidden", parameters = 0)
                val viewModel = viewModel(database)

                advanceUntilIdle()

                assertTrue(viewModel.state.value.isLoadFailed)
                assertFalse(viewModel.state.value.isEmpty)

                driver.execute(identifier = null, sql = "ALTER TABLE history_hidden RENAME TO history", parameters = 0)
                viewModel.retry()
                assertTrue(viewModel.state.value.isLoading)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoadFailed)
                assertTrue(viewModel.state.value.isEmpty)
            }
        }

    private fun viewModel(database: TachiDatabase): StatsViewModel =
        StatsViewModel(
            repository = StatisticsRepository(database, main.testDispatcher),
            environment =
                FakeStatsEnvironment(
                    now = NOW,
                    sources = mapOf(5L to "Bato"),
                    trackers = mapOf(2 to "AniList"),
                    downloaded = 4L,
                ),
        )

    private suspend fun seed(database: TachiDatabase) {
        database.libraryQueries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "One",
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 1L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0,
            viewer_flags = 0,
        )
        HistoryRepository(database, main.testDispatcher).saveHistory(
            key = key,
            record = HistoryRecord(chapterPath = "/c1", lastRead = NOW - DAY, readDuration = 60_000L),
        )
        val tracking = TrackingRepository(database, main.testDispatcher)

        tracking.saveTracking(key, TrackingRecord(syncId = 2, libraryId = 1L, mediaId = 1L, score = 80f))
        tracking.saveTracking(key, TrackingRecord(syncId = 9, libraryId = 1L, mediaId = 2L))
    }

    private companion object {
        // 2026-01-07T12:00Z.
        const val NOW = 1_767_787_200_000L
        const val DAY = 24L * 60 * 60 * 1000
    }
}
