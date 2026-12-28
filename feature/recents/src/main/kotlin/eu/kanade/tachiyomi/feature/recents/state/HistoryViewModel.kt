package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.Preferences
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
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/** The History page: the reading history, grouped as J2K's, with its search and type filter. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val history: HistoryRepository,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState(today = clock.today().date))
    private val limit = MutableStateFlow(FIRST_LIMIT)
    private val query = MutableStateFlow("")
    private val resumes = MutableStateFlow(0)
    private val logger: Logger = Logger.getLogger(HistoryViewModel::class.java.name)

    internal val visibility = RecentsVisibility()

    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val entries =
                shownLimit().flatMapLatest { pageLimit ->
                    if (pageLimit == null) {
                        emptyFlow()
                    } else {
                        recents.historyStream(pageLimit).map { rows -> Page(limit = pageLimit, entries = rows) }
                    }
                }

            val built =
                combine(
                    flow = entries,
                    flow2 = preferences.historySettings(),
                    flow3 = query,
                    flow4 = resumes,
                ) { page, settings, search, _ ->
                    Triple(first = page, second = settings, third = search)
                }.mapLatest { (page, settings, search) -> build(page = page, settings = settings, search = search) }
                    .catch { error ->
                        logger.log(Level.WARNING, "History failed to load", error)
                        _state.update { state -> state.copy(isLoading = false, hasError = true) }
                    }

            built.collect { build -> _state.update(build) }
        }
    }

    // Null while no screen shows the list, which stops its streams.
    private fun shownLimit(): Flow<Int?> =
        combine(flow = limit, flow2 = visibility.shown) { pageLimit, isShown -> pageLimit.takeIf { isShown } }

    fun onEvent(event: HistoryEvent) {
        when (event) {
            is HistoryEvent.QueryChanged -> {
                query.value = event.query
            }

            is HistoryEvent.KindPicked -> {
                preferences.recentsContentType().set(event.filter.preferenceValue)
            }

            is HistoryEvent.ExpandToggled -> {
                _state.update { state ->
                    val toggled = state.toggledKeys

                    state.copy(toggledKeys = if (event.key in toggled) toggled - event.key else toggled + event.key)
                }
            }

            HistoryEvent.LoadMore -> {
                if (_state.value.hasMore) limit.value = _state.value.readLimit * 2
            }

            HistoryEvent.Resumed -> {
                resumes.update { it + 1 }
            }

            is HistoryEvent.ChaptersRemoved -> {
                viewModelScope.launch {
                    for (path in event.chapterPaths) history.deleteHistory(key = event.work, chapterPath = path)
                }
            }

            is HistoryEvent.WorkRemoved -> {
                viewModelScope.launch { recents.deleteWorkHistory(event.work) }
            }

            is HistoryEvent.ChaptersRestored -> {
                viewModelScope.launch {
                    for (chapter in event.chapters) history.saveHistory(key = event.work, record = chapter.toRecord())
                }
            }
        }
    }

    private fun HistoryChapter.toRecord(): HistoryRecord =
        HistoryRecord(chapterPath = path, lastRead = lastRead, readDuration = readDuration)

    private suspend fun build(
        page: Page,
        settings: HistorySettings,
        search: String,
    ): (HistoryUiState) -> HistoryUiState {
        val trimmed = search.trim()
        val shown =
            page.entries.filter { entry ->
                settings.kindFilter.accepts(entry.work.kind) && entry.work.title.contains(trimmed, ignoreCase = true)
            }

        val nextUnread =
            recents.nextUnreadChapters(
                workIds = HistoryItemsBuilder.worksNeedingNextChapter(shown),
                preferences = preferences,
            )
        val today = clock.today()
        val items =
            withContext(defaultDispatcher) {
                HistoryItemsBuilder.build(
                    entries = shown,
                    grouping = settings.grouping,
                    nextUnread = nextUnread,
                    now = clock.now(),
                    zone = today.zone,
                )
            }

        return { state ->
            state.copy(
                isLoading = false,
                hasError = false,
                items = items,
                kindFilter = settings.kindFilter,
                // A type in use stays, or there would be no way back to every type.
                hasNovels =
                    settings.kindFilter != RecentsKindFilter.ALL ||
                        page.entries.any { entry -> entry.work.kind == MediaKind.NOVEL },
                query = search,
                isOutlineOnCovers = settings.isOutlineOnCovers,
                isCollapsedByDefault = settings.isCollapsedByDefault,
                hasMore = page.entries.size >= page.limit,
                readLimit = page.limit,
                today = today.date,
            )
        }
    }

    private data class Page(
        val limit: Int,
        val entries: List<RecentsHistoryEntry>,
    )

    private companion object {
        const val FIRST_LIMIT = 200
    }
}
