package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/** The Recents tab: what is expected tomorrow, and day by day what came out, was read and was added. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // Its data sources and downloads, plus the clock and dispatcher tests replace.
class RecentsViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val library: LibraryRepository,
    private val downloads: RecentsDownloads,
    private val libraryUpdates: LibraryUpdateStarter,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val today = MutableStateFlow(clock.today())
    private val limit = MutableStateFlow(FIRST_LIMIT)
    private val query = MutableStateFlow("")
    private val _state =
        MutableStateFlow(
            RecentsUiState(
                today = today.value.date,
                isSwipeTipPending = !preferences.shownRecentsSwipeTutorial().get(),
            ),
        )
    private val logger: Logger = Logger.getLogger(RecentsViewModel::class.java.name)

    internal val visibility = RecentsVisibility()

    val state: StateFlow<RecentsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                flow = whileShown { limit.flatMapLatest(::sources) },
                flow2 = whileShown { today.flatMapLatest(::forecasts) },
                flow3 = preferences.recentsSettings(),
                flow4 = query,
                flow5 = today,
                transform = ::Request,
            ).mapLatest(::build)
                .catch { error -> fail(error) }
                .collect { list -> _state.update { state -> list.applyTo(state) } }
        }

        viewModelScope.launch {
            val chapters =
                _state
                    .map { state -> state.days }
                    .distinctUntilChanged()
                    .map { days ->
                        days.flatMapTo(HashSet()) { day -> day.items.flatMap { item -> item.downloadChapters() } }
                    }

            preferences
                .downloadButtons(downloads = downloads, chapters = chapters)
                .catch { error -> logger.log(Level.WARNING, "Download states failed to load", error) }
                .collect { buttons -> _state.update { state -> state.copy(downloads = buttons) } }
        }

        viewModelScope.launch {
            whileShown { downloads.queue.distinctUntilChanged() }
                .catch { error -> logger.log(Level.WARNING, "Download queue failed to load", error) }
                .collect { queue -> _state.update { state -> state.copy(queue = queue) } }
        }
    }

    fun onEvent(event: RecentsEvent) {
        _state.update { state -> state.reduce(event) }

        when (event) {
            is RecentsEvent.QueryChanged -> query.value = event.query
            is RecentsEvent.KindPicked -> preferences.recentsContentType().set(event.filter.preferenceValue)
            is RecentsEvent.ShownToggled -> preferences.toggleRecentsContent(event.shown)
            RecentsEvent.ReadToggled -> preferences.showReadInAllRecents().run { set(!get()) }
            RecentsEvent.LoadMore -> loadMore()
            RecentsEvent.Resumed -> today.value = clock.today()
            is RecentsEvent.ReadChanged -> viewModelScope.launch { downloads.changeRead(event, library, preferences) }
            is RecentsEvent.DownloadsRequested -> download(event.requests)
            RecentsEvent.SwipeTipDismissed -> preferences.shownRecentsSwipeTutorial().set(true)
            RecentsEvent.LibraryUpdateRequested -> requestLibraryUpdate()
            RecentsEvent.LibraryUpdateCancelled -> libraryUpdates.stop()
            is RecentsEvent.ItemToggled, RecentsEvent.LibraryUpdateNoticeShown -> Unit
        }
    }

    // Nothing is read while no screen shows the list; what was read stays.
    private fun <T> whileShown(flow: () -> Flow<T>): Flow<T> =
        visibility.shown.flatMapLatest { isShown -> if (isShown) flow() else emptyFlow() }

    private fun sources(limit: Int): Flow<RecentsSources> =
        combine(
            flow = recents.historyStream(limit),
            flow2 = recents.updatesStream(limit),
            flow3 = recents.addedStream(limit),
        ) { history, updates, additions ->
            RecentsSources(limit = limit, history = history, updates = updates, additions = additions)
        }

    // The dates of a large library take a while to read, so the list does not wait for them.
    private fun forecasts(today: RecentsToday): Flow<List<UpcomingForecast>> {
        val tomorrow =
            recents.forecastsStream(today = today, until = today.date.plusDays(1)).flowOn(defaultDispatcher)

        return preferences
            .recentsHiddenContent()
            .changes()
            .map { hidden -> RecentsShown.UPCOMING in RecentsShown.without(hidden) }
            .distinctUntilChanged()
            .flatMapLatest { isShown -> if (isShown) tomorrow else flowOf(emptyList()) }
            .onStart { emit(emptyList()) }
            .distinctUntilChanged()
    }

    private suspend fun build(request: Request): RecentsList {
        val settings = request.settings
        val options =
            RecentsBuildOptions(
                search = request.query.trim(),
                kindFilter = settings.kindFilter,
                isReadShown = settings.isReadShown,
                isSortedByFetch = settings.isSortedByFetch,
            )
        val shown = request.sources.only(settings.shown)
        val sources =
            shown.copy(
                nextUnread =
                    recents.nextUnreadChapters(
                        workIds = RecentsDaysBuilder.worksNeedingNextChapter(sources = shown, options = options),
                        preferences = preferences,
                    ),
            )

        return withContext(defaultDispatcher) {
            val upcoming =
                UpcomingDaysBuilder.days(
                    forecasts = request.forecasts,
                    kindFilter = options.kindFilter,
                    query = options.search,
                )

            RecentsList(
                request = request,
                tomorrow = upcoming.firstOrNull()?.releases.orEmpty(),
                days = RecentsDaysBuilder.build(sources = sources, options = options, zone = request.today.zone),
                hasMore = sources.hasMore,
            )
        }
    }

    private fun fail(error: Throwable) {
        logger.log(Level.WARNING, "Recents failed to load", error)
        _state.update { state -> state.copy(isLoading = false, hasError = true) }
    }

    private fun loadMore() {
        val current = _state.value

        if (current.hasMore) limit.value = current.readLimit * 2
    }

    private fun download(requests: List<RecentsDownloadRequest>) {
        viewModelScope.launch { requests.forEach { request -> downloads.run(request) } }
    }

    private fun requestLibraryUpdate() {
        val notice = libraryUpdates.requestLibraryUpdate()

        _state.update { state -> state.copy(libraryUpdateNotice = notice) }
    }

    private data class Request(
        val sources: RecentsSources,
        val forecasts: List<UpcomingForecast>,
        val settings: RecentsSettings,
        val query: String,
        val today: RecentsToday,
    )

    private data class RecentsList(
        val request: Request,
        val tomorrow: List<UpcomingRelease>,
        val days: List<RecentsDay>,
        val hasMore: Boolean,
    )

    private fun RecentsList.applyTo(state: RecentsUiState): RecentsUiState =
        state.copy(
            today = request.today.date,
            isLoading = false,
            hasError = false,
            tomorrow = tomorrow,
            days = days,
            hasMore = hasMore,
            readLimit = request.sources.limit,
            query = request.query,
            kindFilter = request.settings.kindFilter,
            // A type in use stays, or there would be no way back to every type.
            hasNovels = request.settings.kindFilter != RecentsKindFilter.ALL || request.sources.hasNovels(),
            shown = request.settings.shown,
            isReadShown = request.settings.isReadShown,
            isJoined = request.settings.isJoined,
            isOutlineOnCovers = request.settings.isOutlineOnCovers,
        )

    private fun RecentsSources.hasNovels(): Boolean =
        (history.map { it.work } + updates.map { it.work } + additions.map { it.work })
            .any { work -> work.kind == MediaKind.NOVEL }

    private companion object {
        const val FIRST_LIMIT = 200
    }
}
