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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

/** History tab: the reading history grouped as J2K's History view, with its search and type chip. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // Data, downloads and update job, plus the clock and dispatcher tests replace.
class HistoryViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val history: HistoryRepository,
    private val downloads: RecentsDownloads,
    private val libraryUpdates: LibraryUpdateStarter,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(HistoryUiState())
    private val limit = MutableStateFlow(PAGE_SIZE)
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

            built.collect { state -> _state.value = state }
        }

        viewModelScope.launch {
            val chapters =
                _state
                    .map { state -> state.items }
                    .distinctUntilChanged()
                    .map { items -> items.flatMapTo(HashSet()) { item -> item.downloadChapters() } }

            preferences
                .downloadButtons(downloads = downloads, chapters = chapters)
                .catch { error -> logger.log(Level.WARNING, "Download states failed to load", error) }
                .collect { buttons -> _state.update { state -> state.copy(downloads = buttons) } }
        }
    }

    // Null while no screen shows the list, which stops its streams.
    private fun shownLimit(): Flow<Int?> =
        combine(flow = limit, flow2 = visibility.shown) { pageLimit, isShown -> pageLimit.takeIf { isShown } }

    @Suppress("CyclomaticComplexMethod") // Routes every History, restore and library-update event of one J2K screen.
    fun onEvent(event: HistoryEvent) {
        if (handleLibraryUpdate(event)) return

        when (event) {
            is HistoryEvent.QueryChanged -> {
                query.value = event.query
            }

            is HistoryEvent.KindFilterChanged -> {
                preferences.recentsContentType().set(event.filter.preferenceValue)
            }

            is HistoryEvent.GroupingChanged -> {
                preferences.groupChaptersHistory().set(event.grouping)
            }

            is HistoryEvent.ExpandToggled -> {
                _state.update { state ->
                    val toggled = state.toggledKeys

                    state.copy(toggledKeys = if (event.key in toggled) toggled - event.key else toggled + event.key)
                }
            }

            HistoryEvent.LoadMore -> {
                if (_state.value.hasMore) limit.update { it + PAGE_SIZE }
            }

            HistoryEvent.Resumed -> {
                resumes.update { it + 1 }
            }

            is HistoryEvent.ChapterHistoryRemoved -> {
                viewModelScope.launch { history.deleteHistory(key = event.work, chapterPath = event.chapterPath) }
            }

            is HistoryEvent.WorkHistoryRemoved -> {
                viewModelScope.launch { recents.deleteWorkHistory(event.work) }
            }

            is HistoryEvent.ChapterHistoryRestored -> {
                restore(event)
            }

            is HistoryEvent.DownloadRequested -> {
                viewModelScope.launch { downloads.run(event.request) }
            }

            HistoryEvent.LibraryUpdateRequested,
            HistoryEvent.LibraryUpdateCancelled,
            HistoryEvent.LibraryUpdateNoticeShown,
            -> {
                // Handled before the when above.
            }
        }
    }

    private fun handleLibraryUpdate(event: HistoryEvent): Boolean =
        when (event) {
            HistoryEvent.LibraryUpdateRequested -> {
                val notice = libraryUpdates.requestLibraryUpdate()

                _state.update { state -> state.copy(libraryUpdateNotice = notice) }

                true
            }

            HistoryEvent.LibraryUpdateCancelled -> {
                libraryUpdates.stop()

                true
            }

            HistoryEvent.LibraryUpdateNoticeShown -> {
                _state.update { state -> state.copy(libraryUpdateNotice = null) }

                true
            }

            is HistoryEvent.QueryChanged,
            is HistoryEvent.KindFilterChanged,
            is HistoryEvent.GroupingChanged,
            is HistoryEvent.ExpandToggled,
            HistoryEvent.LoadMore,
            HistoryEvent.Resumed,
            is HistoryEvent.ChapterHistoryRemoved,
            is HistoryEvent.WorkHistoryRemoved,
            is HistoryEvent.ChapterHistoryRestored,
            is HistoryEvent.DownloadRequested,
            -> {
                false
            }
        }

    private fun restore(event: HistoryEvent.ChapterHistoryRestored) {
        val record =
            HistoryRecord(
                chapterPath = event.chapter.path,
                lastRead = event.chapter.lastRead,
                readDuration = event.chapter.readDuration,
            )

        viewModelScope.launch { history.saveHistory(key = event.work, record = record) }
    }

    private suspend fun build(
        page: Page,
        settings: HistorySettings,
        search: String,
    ): HistoryUiState {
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
        val now = clock.now()
        val items =
            withContext(defaultDispatcher) {
                HistoryItemsBuilder.build(
                    entries = shown,
                    grouping = settings.grouping,
                    nextUnread = nextUnread,
                    now = now,
                    zone = clock.zone(),
                )
            }

        return _state.value.copy(
            isLoading = false,
            hasError = false,
            items = items,
            grouping = settings.grouping,
            kindFilter = settings.kindFilter,
            hasNovels = page.entries.any { entry -> entry.work.kind == MediaKind.NOVEL },
            query = search,
            isTitleFirst = settings.isTitleFirst,
            isUniformCovers = settings.isUniformCovers,
            isOutlineOnCovers = settings.isOutlineOnCovers,
            isRemoveButtonShown = settings.isRemoveButtonShown,
            isCollapsedByDefault = settings.isCollapsedByDefault,
            hasMore = page.entries.size >= page.limit,
            builtAt = now,
        )
    }

    private data class Page(
        val limit: Int,
        val entries: List<RecentsHistoryEntry>,
    )

    private companion object {
        const val PAGE_SIZE = 200
    }
}
