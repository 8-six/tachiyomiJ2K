package eu.kanade.tachiyomi.feature.more.state

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.stats.StatsDetailsRepository
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class StatsDetailsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the library opens grouped by series type with the other stats as filters`() =
        withViewModel { viewModel, _ ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(StatsStat.SERIES_TYPE, state.stat)
            assertEquals(
                listOf(
                    StatsDetailsRow(
                        label = StatsLabel.Series(SeriesType.MANGA),
                        count = 2,
                        chaptersRead = 1,
                        totalChapters = 3,
                        scope = LibraryScope(seriesTypes = setOf(SeriesType.MANGA)),
                    ),
                    StatsDetailsRow(
                        label = StatsLabel.Series(SeriesType.WEBTOON),
                        count = 1,
                        readDuration = 90_000L,
                        scope = LibraryScope(seriesTypes = setOf(SeriesType.WEBTOON)),
                    ),
                ),
                state.rows,
            )
            assertEquals(
                listOf(
                    StatsFilterKind.STATUS,
                    StatsFilterKind.LANGUAGE,
                    StatsFilterKind.SOURCE,
                    StatsFilterKind.CATEGORY,
                ),
                state.filters.map { group -> group.kind },
            )
            assertNull(state.period)
        }

    @Test
    fun `sources are named by the app and fall back to their id`() =
        withViewModel { viewModel, scope ->
            viewModel.onEvent(StatsDetailsEvent.StatSelected(StatsStat.SOURCE))
            scope.advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(
                // Ties keep the library's title order: Three (source 7) before Two (Webtoons).
                listOf(StatsLabel.Named("Bato"), StatsLabel.Named("7"), StatsLabel.Named("Webtoons")),
                state.rows.map { row -> row.label },
            )
            assertTrue(state.filters.none { group -> group.kind == StatsFilterKind.SOURCE })
        }

    @Test
    fun `a filter narrows the groups and clearing it brings them back`() =
        withViewModel { viewModel, scope ->
            viewModel.onEvent(StatsDetailsEvent.FilterToggled(StatsKey.Status(2)))
            scope.advanceUntilIdle()

            assertEquals(
                listOf(1),
                viewModel.state.value.rows
                    .map { row -> row.count },
            )
            assertTrue(
                viewModel.state.value.filters
                    .single { group -> group.kind == StatsFilterKind.STATUS }
                    .isActive,
            )

            viewModel.onEvent(StatsDetailsEvent.FilterCleared(StatsFilterKind.STATUS))
            scope.advanceUntilIdle()

            assertEquals(
                listOf(2, 1),
                viewModel.state.value.rows
                    .map { row -> row.count },
            )
        }

    @Test
    fun `tags, categories and the sort follow j2k`() =
        withViewModel { viewModel, scope ->
            viewModel.onEvent(StatsDetailsEvent.StatSelected(StatsStat.TAG))
            scope.advanceUntilIdle()

            assertEquals(
                listOf(StatsLabel.Named("Action"), StatsLabel.Named("Drama")),
                viewModel.state.value.rows
                    .map { row -> row.label },
            )

            viewModel.onEvent(StatsDetailsEvent.StatSelected(StatsStat.CATEGORY))
            viewModel.onEvent(StatsDetailsEvent.SortSelected(StatsSort.PROGRESS_DESC))
            scope.advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(StatsSort.PROGRESS_DESC, state.sort)
            assertEquals(
                listOf(StatsLabel.Named("Reading"), StatsLabel.Resource(R.string.stats_default_category)),
                state.rows.map { row -> row.label },
            )
        }

    @Test
    fun `the read duration lists this week's titles and moves by weeks`() =
        withViewModel { viewModel, scope ->
            viewModel.onEvent(StatsDetailsEvent.StatSelected(StatsStat.READ_DURATION))
            scope.advanceUntilIdle()

            val week = viewModel.state.value
            val weekStart =
                LocalDate
                    .of(2026, 1, 7)
                    .with(TemporalAdjusters.previousOrSame(WeekFields.of(Locale.getDefault()).firstDayOfWeek))

            assertEquals(
                StatsPeriod(
                    start = weekStart,
                    end = weekStart.plusDays(6),
                    readDuration = 90_000L,
                ),
                week.period,
            )
            assertEquals(
                listOf(
                    StatsDetailsRow(
                        label = StatsLabel.Named("Two"),
                        count = 1,
                        chaptersRead = 1,
                        readDuration = 90_000L,
                        sublabel = "Webtoons",
                        workKey = WorkKey(sourceId = 6L, path = "/two"),
                    ),
                ),
                week.rows,
            )
            assertTrue(week.filters.isEmpty())

            viewModel.onEvent(StatsDetailsEvent.PeriodMoved(-1))
            scope.advanceUntilIdle()
            val before = viewModel.state.value

            assertEquals(weekStart.minusDays(7), before.period?.start)
            assertEquals(weekStart.minusDays(1), before.period?.end)
            assertEquals(false, before.period?.isLatest)
            assertTrue(before.isEmpty)

            viewModel.onEvent(StatsDetailsEvent.PeriodMoved(3))
            scope.advanceUntilIdle()
            val latest = viewModel.state.value.period

            assertEquals(weekStart, latest?.start)
            assertEquals(weekStart.plusDays(6), latest?.end)
        }

    @Test
    fun `the read duration shifts by a day, picks a range and highlights a day`() =
        withViewModel { viewModel, scope ->
            viewModel.onEvent(StatsDetailsEvent.StatSelected(StatsStat.READ_DURATION))
            scope.advanceUntilIdle()
            val weekStart =
                LocalDate
                    .of(2026, 1, 7)
                    .with(TemporalAdjusters.previousOrSame(WeekFields.of(Locale.getDefault()).firstDayOfWeek))

            viewModel.onEvent(StatsDetailsEvent.PeriodShifted(-1))
            scope.advanceUntilIdle()
            assertEquals(
                weekStart.minusDays(1),
                viewModel.state.value.period
                    ?.start,
            )

            viewModel
                .onEvent(
                    StatsDetailsEvent.RangeSelected(start = LocalDate.of(2026, 1, 2), end = LocalDate.of(2026, 1, 5)),
                )
            scope.advanceUntilIdle()
            assertEquals(
                StatsPeriod(
                    start = LocalDate.of(2026, 1, 2),
                    end = LocalDate.of(2026, 1, 5),
                    readDuration = 0L,
                    isLatest = false,
                ),
                viewModel.state.value.period,
            )

            viewModel.onEvent(StatsDetailsEvent.DaySelected(LocalDate.of(2026, 1, 3)))
            assertEquals(LocalDate.of(2026, 1, 3), viewModel.state.value.selectedDay)
            viewModel.onEvent(StatsDetailsEvent.DaySelected(LocalDate.of(2026, 1, 3)))
            assertNull(viewModel.state.value.selectedDay)
        }

    @Test
    fun `a failed load shows the error and retry loads again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                driver.execute(identifier = null, sql = "ALTER TABLE chapter RENAME TO chapter_hidden", parameters = 0)
                val viewModel = viewModel(TachiDatabase(driver))

                advanceUntilIdle()
                assertTrue(viewModel.state.value.isLoadFailed)

                driver.execute(identifier = null, sql = "ALTER TABLE chapter_hidden RENAME TO chapter", parameters = 0)
                viewModel.onEvent(StatsDetailsEvent.Retry)
                assertTrue(viewModel.state.value.isLoading)
                advanceUntilIdle()

                assertFalse(viewModel.state.value.isLoadFailed)
                assertTrue(viewModel.state.value.isEmpty)
            }
        }

    @Test
    fun `coming back reads the library again`() =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                seed(driver)
                val viewModel = viewModel(TachiDatabase(driver))

                advanceUntilIdle()
                driver.execute(identifier = null, sql = "UPDATE work SET favorite = 0", parameters = 0)
                viewModel.onEvent(StatsDetailsEvent.Resumed)
                advanceUntilIdle()

                assertEquals(emptyList<StatsDetailsRow>(), viewModel.state.value.rows)
            }
        }

    private fun withViewModel(block: suspend (StatsDetailsViewModel, TestScope) -> Unit) =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                seed(driver)
                val viewModel = viewModel(TachiDatabase(driver))

                advanceUntilIdle()
                block(viewModel, this)
            }
        }

    private fun viewModel(database: TachiDatabase): StatsDetailsViewModel =
        StatsDetailsViewModel(
            repository = StatsDetailsRepository(database, main.testDispatcher),
            environment =
                FakeStatsEnvironment(
                    now = NOW,
                    sources = mapOf(5L to "Bato", 6L to "Webtoons"),
                    languages = mapOf(5L to "en", 6L to "ko", 7L to "en"),
                ),
            defaultDispatcher = main.testDispatcher,
        )

    // One: Bato, ongoing, 1 of 3 read, in Reading. Two: Webtoons, completed, read this week. Three: unknown source.
    private fun seed(driver: SqlDriver) {
        listOf(
            "INSERT INTO work (id, source_id, path, title, kind, favorite, status) VALUES " +
                "(1, 5, '/one', 'One', 'MANGA', 1, 1), (2, 6, '/two', 'Two', 'MANGA', 1, 2), " +
                "(3, 7, '/three', 'Three', 'MANGA', 1, 1)",
            "INSERT INTO work_genre (work_id, position, name) VALUES " +
                "(1, 0, 'Action'), (2, 0, 'Drama'), (3, 0, 'action')",
            "INSERT INTO category (id, name, kind) VALUES (4, 'Reading', 'MANGA')",
            "INSERT INTO work_category (work_id, category_id) VALUES (1, 4)",
            "INSERT INTO chapter (work_id, path, title, source_order, position, read, bookmarked) VALUES " +
                "(1, '/c1', 'C1', 0, 0, 1, 0), (1, '/c2', 'C2', 1, 1, 0, 0), (1, '/c3', 'C3', 2, 2, 0, 0)",
            "INSERT INTO history (work_id, chapter_path, last_read, read_duration) VALUES (2, '/t1', $NOW, 90000)",
        ).forEach { sql -> driver.execute(identifier = null, sql = sql, parameters = 0) }
    }

    private companion object {
        // 2026-01-07T12:00Z.
        const val NOW = 1_767_787_200_000L
    }
}
