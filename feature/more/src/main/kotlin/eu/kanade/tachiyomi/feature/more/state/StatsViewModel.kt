package eu.kanade.tachiyomi.feature.more.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.StatisticsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.logging.Level
import java.util.logging.Logger

/** J2K's statistics screen: library totals and distributions, loaded once and on retry. */
@Inject
@Suppress("TooGenericExceptionCaught") // A failed load shows the error state with Retry instead of a crash.
class StatsViewModel(
    private val repository: StatisticsRepository,
    private val environment: StatsEnvironment,
) : ViewModel() {
    private val _state = MutableStateFlow(StatsUiState())
    private val logger = Logger.getLogger(StatsViewModel::class.java.name)

    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() {
        _state.update { state -> state.copy(isLoading = true, isLoadFailed = false) }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val zone = environment.zone()
                val today = Instant.ofEpochMilli(environment.nowMillis()).atZone(zone).toLocalDate()
                val since =
                    today
                        .minusDays(STATS_DAYS - 1L)
                        .atStartOfDay(zone)
                        .toInstant()
                        .toEpochMilli()
                val data =
                    StatsData(
                        overview = repository.getLibraryOverview(),
                        statuses = repository.getStatusCounts(),
                        kinds = repository.getKindCounts(),
                        sources = repository.getSourceCounts(),
                        trackers = repository.getTrackerStatistics(),
                        days = repository.getReadingDays(since = since, zone = zone),
                        downloadedChapters = environment.downloadedChapters(),
                    )

                _state.value = data.toUiState(environment = environment, today = today)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logger.log(Level.WARNING, "Statistics failed to load", error)
                _state.update { state -> state.copy(isLoading = false, isLoadFailed = true) }
            }
        }
    }
}
