package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import eu.kanade.tachiyomi.feature.recents.RecentsDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/** The Upcoming page: the releases predicted from the chapter dates the library already holds. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class UpcomingViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val today = MutableStateFlow(clock.today())
    private val _state = MutableStateFlow(UpcomingUiState())
    private val logger: Logger = Logger.getLogger(UpcomingViewModel::class.java.name)

    val state: StateFlow<UpcomingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val kindFilter = preferences.recentsContentType().changes().map(RecentsKindFilter::fromPreference)
            val agenda =
                combine(
                    flow =
                        today.flatMapLatest { day ->
                            recents.forecastsStream(today = day, until = lastUpcomingDay(day.date))
                        },
                    flow2 = kindFilter,
                    flow3 = preferences.outlineOnCovers().changes(),
                    transform = ::agenda,
                ).flowOn(defaultDispatcher)
                    .catch { error ->
                        logger.log(Level.WARNING, "Upcoming releases failed to load", error)
                        _state.update { state -> state.copy(isLoading = false, hasError = true) }
                    }

            // The dates of a large library take a while to read, so changes made off screen wait for the next visit.
            val shown =
                _state.subscriptionCount
                    .map { count -> count > 0 }
                    .distinctUntilChanged()
                    .flatMapLatest { isShown -> if (isShown) agenda else emptyFlow() }

            shown.collect { next -> _state.value = next }
        }
    }

    fun onEvent(event: UpcomingEvent) {
        when (event) {
            is UpcomingEvent.KindPicked -> preferences.recentsContentType().set(event.filter.preferenceValue)
            UpcomingEvent.Resumed -> today.value = clock.today()
        }
    }

    private fun agenda(
        forecasts: List<UpcomingForecast>,
        kindFilter: RecentsKindFilter,
        isOutlineOnCovers: Boolean,
    ): UpcomingUiState =
        UpcomingUiState(
            isLoading = false,
            days = UpcomingDaysBuilder.days(forecasts = forecasts, kindFilter = kindFilter),
            kindFilter = kindFilter,
            // A type in use stays, or there would be no way back to every type.
            hasNovels =
                kindFilter != RecentsKindFilter.ALL ||
                    forecasts.any { forecast -> forecast.work.kind == MediaKind.NOVEL },
            isOutlineOnCovers = isOutlineOnCovers,
        )
}
