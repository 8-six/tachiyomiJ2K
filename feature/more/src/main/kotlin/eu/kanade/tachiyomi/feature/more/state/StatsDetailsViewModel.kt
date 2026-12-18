package eu.kanade.tachiyomi.feature.more.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.stats.StatsCalculator
import eu.kanade.tachiyomi.core.data.stats.StatsDetailsRepository
import eu.kanade.tachiyomi.core.data.stats.StatsQuery
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.data.stats.StatsWork
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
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
) : ViewModel() {
    private val _state = MutableStateFlow(StatsDetailsUiState())
    private val calculator = StatsCalculator(environment)
    private val logger = Logger.getLogger(StatsDetailsViewModel::class.java.name)
    private var works: List<StatsWork> = emptyList()
    private var query = StatsQuery()
    private var periodEnd: LocalDate = today()
    private var periodJob: Job? = null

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
                periodEnd = minOf(a = periodEnd.plusWeeks(event.weeks.toLong()), b = today())
                show()
            }

            StatsDetailsEvent.Retry -> {
                _state.update { state -> state.copy(isLoading = true, isLoadFailed = false) }
                load()
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                works = repository.getWorks()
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
        periodJob?.cancel()

        if (query.stat == StatsStat.READ_DURATION) {
            showPeriod()

            return
        }

        val filters =
            calculator
                .options(works)
                .toFilterGroups(filter = query.filter, environment = environment)
                .filter { group -> group.kind.stat != query.stat }

        _state.value =
            StatsDetailsUiState(
                isLoading = false,
                stat = query.stat,
                sort = query.sort,
                filters = filters,
                rows = calculator.groups(works = works, query = query).map { group -> group.toRow(environment) },
            )
    }

    private fun showPeriod() {
        val zone = environment.zone()
        val start = periodEnd.minusDays(PERIOD_DAYS - 1L)
        val period = StatsPeriod(start = start, end = periodEnd, isLatest = periodEnd >= today())

        _state.update { state ->
            state.copy(isLoading = true, stat = query.stat, sort = query.sort, filters = emptyList(), period = period)
        }

        periodJob =
            viewModelScope.launch {
                try {
                    val reading =
                        repository.getReadingBetween(
                            start = start.atStartOfDay(zone).toInstant().toEpochMilli(),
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
                            rows = reading.map { work -> work.toRow() },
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

    private fun today(): LocalDate =
        Instant.ofEpochMilli(environment.nowMillis()).atZone(environment.zone()).toLocalDate()

    private companion object {
        const val PERIOD_DAYS = 7
    }
}
