package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsAddedWork
import eu.kanade.tachiyomi.core.data.recents.RecentsHistoryEntry
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate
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

/** Recents tab: J2K's mix of chapters to continue, new chapters and new additions. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // Its three data sources and downloads, plus the clock and dispatcher tests replace.
class RecentsViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val history: HistoryRepository,
    private val library: LibraryRepository,
    private val downloads: RecentsDownloads,
    private val libraryUpdates: LibraryUpdateStarter,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(RecentsUiState())
    private val limit = MutableStateFlow(PAGE_SIZE)
    private val query = MutableStateFlow("")
    private val groupedMode = MutableStateFlow(true)
    private val resumes = MutableStateFlow(0)
    private val logger: Logger = Logger.getLogger(RecentsViewModel::class.java.name)

    internal val visibility = RecentsVisibility()

    val state: StateFlow<RecentsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val pages =
                shownLimit().flatMapLatest { pageLimit ->
                    if (pageLimit == null) {
                        emptyFlow()
                    } else {
                        combine(
                            flow = recents.historyStream(pageLimit),
                            flow2 = recents.updatesStream(pageLimit),
                            flow3 = recents.addedStream(pageLimit),
                        ) { entries, updates, additions ->
                            Page(limit = pageLimit, history = entries, updates = updates, additions = additions)
                        }
                    }
                }

            val built =
                combine(
                    flow = pages,
                    flow2 = preferences.recentsSettings(),
                    flow3 = query,
                    flow4 = groupedMode,
                    flow5 = resumes,
                ) { page, settings, search, grouped, _ ->
                    Request(page = page, settings = settings, search = search, isGrouped = grouped)
                }.mapLatest(::build)
                    .catch { error ->
                        logger.log(Level.WARNING, "Recents failed to load", error)
                        _state.update { state -> state.copy(isLoading = false, hasError = true) }
                    }

            built.collect { state -> _state.value = state }
        }

        viewModelScope.launch {
            val chapters =
                _state
                    .map { state -> state.sections }
                    .distinctUntilChanged()
                    .map { sections ->
                        sections.flatMapTo(HashSet()) { section ->
                            section.entries.map { entry -> entry.downloadChapter() }
                        }
                    }

            preferences
                .downloadButtons(downloads = downloads, chapters = chapters)
                .catch { error -> logger.log(Level.WARNING, "Download states failed to load", error) }
                .collect { buttons -> _state.update { state -> state.copy(downloads = buttons) } }
        }
    }

    // Null while no screen shows the list, which stops its streams.
    private fun shownLimit(): Flow<Int?> =
        combine(flow = limit, flow2 = visibility.shown) { pageLimit, isShown -> pageLimit.takeIf { isShown } }

    fun onEvent(event: RecentsEvent) {
        when (event) {
            is RecentsEvent.ModeSet -> {
                groupedMode.value = event.isGrouped
            }

            is RecentsEvent.QueryChanged -> {
                query.value = event.query
            }

            is RecentsEvent.KindFilterChanged -> {
                preferences.recentsContentType().set(event.filter.preferenceValue)
            }

            RecentsEvent.LoadMore -> {
                if (_state.value.hasMore) limit.update { it + PAGE_SIZE }
            }

            RecentsEvent.Resumed -> {
                resumes.update { it + 1 }
            }

            is RecentsEvent.HistoryChanged -> {
                onHistoryChanged(event.event)
            }

            is RecentsEvent.UpdatesChanged -> {
                onUpdatesChanged(event.event)
            }

            RecentsEvent.LibraryUpdateRequested -> {
                val notice = libraryUpdates.requestLibraryUpdate()

                _state.update { state -> state.copy(libraryUpdateNotice = notice) }
            }

            RecentsEvent.LibraryUpdateCancelled -> {
                libraryUpdates.stop()
            }

            RecentsEvent.LibraryUpdateNoticeShown -> {
                _state.update { state -> state.copy(libraryUpdateNotice = null) }
            }
        }
    }

    // Reading rows only remove or restore history; the rest of the History events have no row here.
    private fun onHistoryChanged(event: HistoryEvent) {
        val change: (suspend () -> Unit)? =
            when (event) {
                is HistoryEvent.ChapterHistoryRemoved -> {
                    { history.deleteHistory(key = event.work, chapterPath = event.chapterPath) }
                }

                is HistoryEvent.WorkHistoryRemoved -> {
                    { recents.deleteWorkHistory(event.work) }
                }

                is HistoryEvent.ChapterHistoryRestored -> {
                    { history.saveHistory(key = event.work, record = event.chapter.toRecord()) }
                }

                is HistoryEvent.DownloadRequested -> {
                    { downloads.run(event.request) }
                }

                is HistoryEvent.QueryChanged,
                is HistoryEvent.KindFilterChanged,
                is HistoryEvent.GroupingChanged,
                is HistoryEvent.ExpandToggled,
                HistoryEvent.LoadMore,
                HistoryEvent.Resumed,
                HistoryEvent.LibraryUpdateRequested,
                HistoryEvent.LibraryUpdateCancelled,
                HistoryEvent.LibraryUpdateNoticeShown,
                -> {
                    null
                }
            }

        change?.let { block -> viewModelScope.launch { block() } }
    }

    // New chapter and addition rows only mark their chapter read or unread and download it.
    private fun onUpdatesChanged(event: UpdatesEvent) {
        val change: (suspend () -> Unit)? =
            when (event) {
                is UpdatesEvent.ReadChanged -> {
                    {
                        library.setChapterRead(key = event.work, chapterPath = event.chapterPath, read = event.isRead)

                        if (event.isRead) {
                            downloads.removeDownloadAfterMarkedRead(
                                library = library,
                                preferences = preferences,
                                key = event.work,
                                chapterPath = event.chapterPath,
                            )
                        }
                    }
                }

                is UpdatesEvent.DownloadRequested -> {
                    { downloads.run(event.request) }
                }

                is UpdatesEvent.QueryChanged,
                is UpdatesEvent.KindFilterChanged,
                is UpdatesEvent.ExpandToggled,
                UpdatesEvent.LoadMore,
                UpdatesEvent.Resumed,
                UpdatesEvent.LibraryUpdateRequested,
                UpdatesEvent.LibraryUpdateCancelled,
                UpdatesEvent.LibraryUpdateNoticeShown,
                -> {
                    null
                }
            }

        change?.let { block -> viewModelScope.launch { block() } }
    }

    private suspend fun build(request: Request): RecentsUiState {
        val page = request.page
        val settings = request.settings
        val withoutNext =
            RecentsSources(
                history = page.history,
                updates = page.updates,
                additions = page.additions,
                nextUnread = emptyMap(),
            )
        val sources =
            withoutNext.copy(
                nextUnread =
                    recents.nextUnreadChapters(
                        workIds = RecentsEntriesBuilder.worksNeedingNextChapter(withoutNext),
                        preferences = preferences,
                    ),
            )
        val options =
            RecentsBuildOptions(
                isGrouped = request.isGrouped,
                search = request.search.trim(),
                kindFilter = settings.kindFilter,
                isReadShown = settings.isReadShown,
            )
        val sections =
            withContext(defaultDispatcher) { RecentsEntriesBuilder.build(sources = sources, options = options) }

        val isUngrouped = !options.isGrouped || options.search.isNotEmpty()

        return _state.value.copy(
            isLoading = false,
            hasError = false,
            isGrouped = request.isGrouped,
            sections = sections,
            kindFilter = settings.kindFilter,
            hasNovels = page.hasNovels(),
            query = request.search,
            isTitleFirst = settings.isTitleFirst,
            isUniformCovers = settings.isUniformCovers,
            isOutlineOnCovers = settings.isOutlineOnCovers,
            isRemoveButtonShown = settings.isRemoveButtonShown,
            // The grouped view shows J2K's fixed handful of rows; only the flat list pages.
            hasMore = isUngrouped && page.isFull(),
            builtAt = clock.now(),
        )
    }

    private fun Page.isFull(): Boolean = history.size >= limit || updates.size >= limit || additions.size >= limit

    private fun Page.hasNovels(): Boolean =
        history.any { entry -> entry.work.kind == MediaKind.NOVEL } ||
            updates.any { update -> update.work.kind == MediaKind.NOVEL } ||
            additions.any { addition -> addition.work.kind == MediaKind.NOVEL }

    private fun HistoryChapter.toRecord(): HistoryRecord =
        HistoryRecord(chapterPath = path, lastRead = lastRead, readDuration = readDuration)

    private data class Page(
        val limit: Int,
        val history: List<RecentsHistoryEntry>,
        val updates: List<RecentsUpdate>,
        val additions: List<RecentsAddedWork>,
    )

    private data class Request(
        val page: Page,
        val settings: RecentsSettings,
        val search: String,
        val isGrouped: Boolean,
    )

    private companion object {
        const val PAGE_SIZE = 200
    }
}
