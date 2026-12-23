package eu.kanade.tachiyomi.feature.more.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.stats.StatsCalculator
import eu.kanade.tachiyomi.core.data.stats.StatsDetailsRepository
import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsOptions
import eu.kanade.tachiyomi.core.data.stats.StatsQuery
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.data.stats.StatsWork
import eu.kanade.tachiyomi.feature.more.MoreDefaultDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's `StatsDetailsController`: the library is read once, then each stat, sort and filter groups it again; the read
 * duration reads the titles of one week, today's by default.
 */
@Inject
@Suppress("TooGenericExceptionCaught") // A failed load shows the error state with Retry instead of a crash.
class StatsDetailsViewModel(
    private val repository: StatsDetailsRepository,
    private val environment: StatsEnvironment,
    @param:MoreDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(StatsDetailsUiState())
    private val calculator = StatsCalculator(environment)
    private val logger = Logger.getLogger(StatsDetailsViewModel::class.java.name)
    private var works: List<StatsWork> = emptyList()
    private var options: StatsOptions? = null
    private var query = StatsQuery()
    private var periodStart: LocalDate = weekStart(today())
    private var periodEnd: LocalDate = periodStart.plusDays(PERIOD_DAYS - 1L)
    private var computeJob: Job? = null
    private var periodJob: Job? = null
    private var loadJob: Job? = null

    val state: StateFlow<StatsDetailsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onEvent(event: StatsDetailsEvent) {
        when (event) {
            is StatsDetailsEvent.StatSelected -> {
                query = query.copy(stat = event.stat)
                show()
            }

            is StatsDetailsEvent.SortSelected -> {
                query = query.copy(sort = event.sort)
                show()
            }

            is StatsDetailsEvent.FilterToggled -> {
                query = query.copy(filter = query.filter.toggle(event.key))
                show()
            }

            is StatsDetailsEvent.FilterCleared -> {
                query = query.copy(filter = query.filter.clear(event.kind))
                show()
            }

            is StatsDetailsEvent.PeriodMoved -> {
                movePeriod(days = event.weeks * PERIOD_DAYS.toLong(), maxStart = weekStart(today()))
                show()
            }

            is StatsDetailsEvent.PeriodShifted -> {
                movePeriod(days = event.days.toLong(), maxStart = today())
                show()
            }

            is StatsDetailsEvent.RangeSelected -> {
                val start = minOf(a = event.start, b = event.end)
                val end = maxOf(a = event.start, b = event.end)

                periodStart = start
                periodEnd = end
                _state.update { state -> state.copy(selectedDay = null) }
                show()
            }

            is StatsDetailsEvent.DaySelected -> {
                _state.update { state ->
                    state.copy(selectedDay = if (state.selectedDay == event.day) null else event.day)
                }
            }

            StatsDetailsEvent.FiltersCleared -> {
                query = query.copy(filter = StatsFilter())
                show()
            }

            StatsDetailsEvent.Resumed -> {
                if (loadJob?.isActive != true) load()
            }

            StatsDetailsEvent.Retry -> {
                _state.update { state -> state.copy(isLoading = true, isLoadFailed = false) }
                load()
            }
        }
    }

    private fun load() {
        loadJob =
            viewModelScope.launch {
                try {
                    works = repository.getWorks()
                    options = withContext(defaultDispatcher) { calculator.options(works) }

                    show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    fail(error)
                }
            }
    }

    // Grouping a library is quick, so only the week of the read duration goes back to the database.
    private fun show() {
        computeJob?.cancel()
        periodJob?.cancel()

        if (query.stat == StatsStat.READ_DURATION) {
            showPeriod()

            return
        }

        val current = query

        computeJob =
            viewModelScope.launch {
                val filters = withContext(defaultDispatcher) { filterGroups(current) }

                _state.value =
                    StatsDetailsUiState(
                        isLoading = false,
                        stat = current.stat,
                        sort = current.sort,
                        filters = filters,
                        rows = withContext(defaultDispatcher) { rows(current) },
                    )
            }
    }

    private fun filterGroups(query: StatsQuery): List<StatsFilterGroup> {
        val known = options ?: calculator.options(works)

        return known
            .toFilterGroups(filter = query.filter, environment = environment)
            .filter { group -> group.kind.stat != query.stat }
    }

    private fun rows(query: StatsQuery): List<StatsDetailsRow> =
        calculator
            .groups(works = works, query = query)
            .map { group -> group.toRow(environment = environment, filter = query.filter) }
            .filterEmpty(query.stat)

    private fun showPeriod() {
        val zone = environment.zone()
        val period = StatsPeriod(start = periodStart, end = periodEnd, isLatest = periodEnd >= today())

        _state.update { state ->
            state.copy(isLoading = true, stat = query.stat, sort = query.sort, filters = emptyList(), period = period)
        }

        periodJob =
            viewModelScope.launch {
                try {
                    val reading =
                        repository.getReadingBetween(
                            start = periodStart.atStartOfDay(zone).toInstant().toEpochMilli(),
                            end =
                                periodEnd
                                    .plusDays(1)
                                    .atStartOfDay(zone)
                                    .toInstant()
                                    .toEpochMilli(),
                        )

                    _state.update { state ->
                        state.copy(
                            isLoading = false,
                            isLoadFailed = false,
                            rows = reading.map { work -> work.toRow(environment) },
                            period = period.copy(readDuration = reading.sumOf { work -> work.readDuration }),
                        )
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    fail(error)
                }
            }
    }

    private fun fail(error: Exception) {
        logger.log(Level.WARNING, "Detailed statistics failed to load", error)
        _state.update { state -> state.copy(isLoading = false, isLoadFailed = true) }
    }

    private fun movePeriod(
        days: Long,
        maxStart: LocalDate,
    ) {
        val length = ChronoUnit.DAYS.between(periodStart, periodEnd)
        val candidate =
            if (days > 0) minOf(a = periodStart.plusDays(days), b = maxStart) else periodStart.plusDays(days)

        periodStart = candidate
        periodEnd = candidate.plusDays(length)
    }

    private fun weekStart(day: LocalDate): LocalDate {
        val firstDay = WeekFields.of(Locale.getDefault()).firstDayOfWeek

        return day.with(TemporalAdjusters.previousOrSame(firstDay))
    }

    private fun today(): LocalDate =
        Instant.ofEpochMilli(environment.nowMillis()).atZone(environment.zone()).toLocalDate()

    private companion object {
        const val PERIOD_DAYS = 7
    }
}
