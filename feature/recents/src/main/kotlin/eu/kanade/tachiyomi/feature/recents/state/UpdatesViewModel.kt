package eu.kanade.tachiyomi.feature.recents.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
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

/** Updates tab: chapters the library update fetched, by day as J2K's Updates view. */
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LongParameterList") // Data, downloads and the update job, plus the clock and dispatcher tests replace.
class UpdatesViewModel(
    private val preferences: Preferences,
    private val recents: RecentsRepository,
    private val library: LibraryRepository,
    private val downloads: RecentsDownloads,
    private val libraryUpdates: LibraryUpdateStarter,
    private val clock: RecentsClock,
    @param:RecentsDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(UpdatesUiState())
    private val limit = MutableStateFlow(PAGE_SIZE)
    private val query = MutableStateFlow("")
    private val resumes = MutableStateFlow(0)
    private val logger: Logger = Logger.getLogger(UpdatesViewModel::class.java.name)

    internal val visibility = RecentsVisibility()

    val state: StateFlow<UpdatesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val updates =
                shownLimit().flatMapLatest { pageLimit ->
                    if (pageLimit == null) {
                        emptyFlow()
                    } else {
                        recents.updatesStream(pageLimit).map { rows -> Page(limit = pageLimit, updates = rows) }
                    }
                }

            val built =
                combine(
                    flow = updates,
                    flow2 = preferences.updatesSettings(),
                    flow3 = query,
                    flow4 = resumes,
                ) { page, settings, search, _ ->
                    Triple(first = page, second = settings, third = search)
                }.mapLatest { (page, settings, search) -> build(page = page, settings = settings, search = search) }
                    .catch { error ->
                        logger.log(Level.WARNING, "Updates failed to load", error)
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
                            section.items.flatMap { item -> item.downloadChapters() }
                        }
                    }

            preferences
                .downloadButtons(downloads = downloads, chapters = chapters)
                .catch { error -> logger.log(Level.WARNING, "Download states failed to load", error) }
                .collect { buttons -> _state.update { state -> state.copy(downloads = buttons) } }
        }
    }

    private fun markRead(event: UpdatesEvent.ReadChanged) {
        viewModelScope.launch {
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

    // Null while no screen shows the list, which stops its streams.
    private fun shownLimit(): Flow<Int?> =
        combine(flow = limit, flow2 = visibility.shown) { pageLimit, isShown -> pageLimit.takeIf { isShown } }

    fun onEvent(event: UpdatesEvent) {
        when (event) {
            is UpdatesEvent.QueryChanged -> {
                query.value = event.query
            }

            is UpdatesEvent.KindFilterChanged -> {
                preferences.recentsContentType().set(event.filter.preferenceValue)
            }

            is UpdatesEvent.ExpandToggled -> {
                _state.update { state ->
                    val toggled = state.toggledKeys

                    state.copy(toggledKeys = if (event.key in toggled) toggled - event.key else toggled + event.key)
                }
            }

            UpdatesEvent.LoadMore -> {
                if (_state.value.hasMore) limit.update { it + PAGE_SIZE }
            }

            UpdatesEvent.Resumed -> {
                resumes.update { it + 1 }
            }

            is UpdatesEvent.ReadChanged -> {
                markRead(event)
            }

            is UpdatesEvent.DownloadRequested -> {
                viewModelScope.launch { downloads.run(event.request) }
            }

            UpdatesEvent.LibraryUpdateRequested -> {
                val notice = libraryUpdates.requestLibraryUpdate()

                _state.update { state -> state.copy(libraryUpdateNotice = notice) }
            }

            UpdatesEvent.LibraryUpdateCancelled -> {
                libraryUpdates.stop()
            }

            UpdatesEvent.LibraryUpdateNoticeShown -> {
                _state.update { state -> state.copy(libraryUpdateNotice = null) }
            }
        }
    }

    private suspend fun build(
        page: Page,
        settings: UpdatesSettings,
        search: String,
    ): UpdatesUiState {
        val trimmed = search.trim()
        val shown =
            page.updates.filter { update ->
                settings.kindFilter.accepts(update.work.kind) && update.work.title.contains(trimmed, ignoreCase = true)
            }

        val sections =
            withContext(defaultDispatcher) {
                UpdatesSectionsBuilder.build(
                    updates = shown,
                    isSortedByFetch = settings.isSortedByFetch,
                    zone = clock.zone(),
                )
            }

        return _state.value.copy(
            isLoading = false,
            hasError = false,
            sections = sections,
            kindFilter = settings.kindFilter,
            hasNovels = page.updates.any { update -> update.work.kind == MediaKind.NOVEL },
            query = search,
            isTitleFirst = settings.isTitleFirst,
            isUniformCovers = settings.isUniformCovers,
            isOutlineOnCovers = settings.isOutlineOnCovers,
            isUpdatedTimeShown = settings.isUpdatedTimeShown,
            isSortedByFetch = settings.isSortedByFetch,
            isCollapsedByDefault = settings.isCollapsedByDefault,
            hasMore = page.updates.size >= page.limit,
            builtAt = clock.now(),
            lastUpdatedAt = settings.lastUpdatedAt,
        )
    }

    private data class Page(
        val limit: Int,
        val updates: List<RecentsUpdate>,
    )

    private companion object {
        const val PAGE_SIZE = 200
    }
}
