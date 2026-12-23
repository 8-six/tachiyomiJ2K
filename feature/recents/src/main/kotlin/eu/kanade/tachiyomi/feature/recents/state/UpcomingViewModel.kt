package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.domain.release.ReleasePredictor
import eu.kanade.tachiyomi.feature.recents.RecentsClock
import eu.kanade.tachiyomi.feature.recents.RecentsDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.logging.Level
import java.util.logging.Logger

/** Upcoming tab: the calendar of releases predicted from the chapter dates the library already holds. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class UpcomingViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val libraryUpdates: LibraryUpdateStarter,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val day = MutableStateFlow(today())
    private val query = MutableStateFlow("")
    private val _state = MutableStateFlow(UpcomingUiState(today = day.value.date))
    private val logger: Logger = Logger.getLogger(UpcomingViewModel::class.java.name)

    val state: StateFlow<UpcomingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val kindFilter =
                preferences.recentsContentType().changes().map { value -> RecentsKindFilter.fromPreference(value) }

            val calendar =
                combine(
                    flow = day.flatMapLatest(::library),
                    flow2 = kindFilter,
                    flow3 = query,
                    flow4 = preferences.outlineOnCovers().changes(),
                    transform = ::calendar,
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
                    .flatMapLatest { isShown -> if (isShown) calendar else emptyFlow() }

            shown.collect { next -> _state.update { state -> state.showing(next) } }
        }
    }

    fun onEvent(event: UpcomingEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is UpcomingEvent.QueryChanged -> {
                query.value = event.query
            }

            is UpcomingEvent.KindFilterChanged -> {
                preferences.recentsContentType().set(event.filter.preferenceValue)
            }

            UpcomingEvent.Resumed -> {
                day.value = today()
            }

            UpcomingEvent.LibraryUpdateRequested -> {
                val notice = libraryUpdates.requestLibraryUpdate()

                _state.update { state -> state.copy(libraryUpdateNotice = notice) }
            }

            UpcomingEvent.LibraryUpdateCancelled -> {
                libraryUpdates.stop()
            }

            UpcomingEvent.PreviousMonthClicked,
            UpcomingEvent.NextMonthClicked,
            is UpcomingEvent.DayClicked,
            UpcomingEvent.WholeMonthClicked,
            UpcomingEvent.LibraryUpdateNoticeShown,
            -> {
                // The reducer above does all of it.
            }
        }
    }

    private fun today(): Today {
        val zone = clock.zone()

        return Today(date = Instant.ofEpochMilli(clock.now()).atZone(zone).toLocalDate(), zone = zone)
    }

    private fun library(day: Today): Flow<Library> {
        val since = day.date.minusDays(ReleasePredictor.HISTORY_DAYS).atStartOfDay(day.zone)

        val histories =
            recents.releaseHistoriesStream(
                statuses = ReleasePredictor.activeStatuses,
                since = since.toInstant().toEpochMilli(),
            )
        val libraries =
            histories.map { entries ->
                Library(
                    today = day.date,
                    hasNovels = entries.any { entry -> entry.work.kind == MediaKind.NOVEL },
                    forecasts = UpcomingDaysBuilder.forecasts(histories = entries, today = day.date, zone = day.zone),
                )
            }

        return libraries.distinctUntilChanged()
    }

    private fun calendar(
        library: Library,
        kindFilter: RecentsKindFilter,
        search: String,
        isOutlineOnCovers: Boolean,
    ): UpcomingUiState =
        UpcomingUiState(
            today = library.today,
            isLoading = false,
            days = UpcomingDaysBuilder.days(library.forecasts, kindFilter, search),
            kindFilter = kindFilter,
            // A type chip in use stays, or there would be no way back to every type.
            hasNovels = library.hasNovels || kindFilter != RecentsKindFilter.ALL,
            query = search,
            isOutlineOnCovers = isOutlineOnCovers,
        )

    private data class Today(
        val date: LocalDate,
        val zone: ZoneId,
    )

    private data class Library(
        val today: LocalDate,
        val hasNovels: Boolean,
        val forecasts: List<UpcomingForecast>,
    )
}

// The month and day the user went to outlive a rebuild while they still exist.
private fun UpcomingUiState.showing(next: UpcomingUiState): UpcomingUiState =
    next.copy(
        month = month.coerceAtLeast(YearMonth.from(next.today)),
        selectedDay = selectedDay?.takeIf { date -> date in next.releaseCounts },
        libraryUpdateNotice = libraryUpdateNotice,
    )
