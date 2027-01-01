package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourcesSettings
import eu.kanade.tachiyomi.domain.browse.GlobalSearchSources
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.BrowseClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's GlobalSearchPresenter: asks the picked sources through [coordinator] and fills one row per source as each
 * answers. A new query, a new set of sources or leaving the screen cancels the sources still asked.
 */
@Suppress("TooManyFunctions") // One handler per event family plus the search steps they share.
class GlobalSearchViewModel(
    initialQuery: String,
    private val services: SourceServices,
    private val coordinator: GlobalSearchCoordinator,
    private val icons: BrowseSourceIcons,
    private val clock: BrowseClock,
    extensionFilter: String? = null,
) : ViewModel() {
    private val extension = MutableStateFlow(extensionFilter?.takeIf { filter -> filter.isNotBlank() })
    private val categories =
        SourceCategoryEditor(
            preferences = services.preferences,
            active = services.preferences.globalSearchSourceCategory(),
            sources = services.sources,
        )
    private val _state =
        MutableStateFlow(
            GlobalSearchUiState(
                request = GlobalSearchRequest(query = initialQuery.trim()),
                searchText = initialQuery.trim(),
                isHistoryOpen = initialQuery.isBlank(),
            ),
        )
    private val logger = Logger.getLogger(GlobalSearchViewModel::class.java.name)
    private var targets: List<GlobalSearchTarget> = emptyList()
    private var libraryKeys: Set<WorkKey> = emptySet()

    // Holds the search and its retries, so a new search cancels both.
    private var session: CoroutineScope = newSession()
    private val removal = LibraryRemoval(services.library)
    private val webViewRetry = WebViewReturnRetry()
    private var webViewSourceId: Long? = null

    val state: StateFlow<GlobalSearchUiState> = _state.asStateFlow()

    init {
        watchSources()
        watchLibrary()
        watchSettings()
    }

    override fun onCleared() {
        removal.settle()
    }

    fun onEvent(event: GlobalSearchEvent) {
        when (event) {
            is GlobalSearchEvent.Search -> onSearchEvent(event)
            is GlobalSearchEvent.Entries -> onEntriesEvent(event)
            is GlobalSearchEvent.WebView -> onWebViewEvent(event)
        }
    }

    private fun onWebViewEvent(event: GlobalSearchEvent.WebView) {
        when (event) {
            is GlobalSearchEvent.WebViewOpened -> {
                webViewSourceId = event.sourceId
                webViewRetry.onOpened()
            }

            GlobalSearchEvent.Resumed -> {
                val sourceId = webViewSourceId

                if (webViewRetry.onReturned() && sourceId != null && isFailed(sourceId)) retry(sourceId)
            }
        }
    }

    private fun isFailed(sourceId: Long): Boolean =
        _state.value.rows.any { row -> row.source.id == sourceId && row.status is GlobalSearchRowStatus.Failed }

    @Suppress("CyclomaticComplexMethod") // One flat branch per event; each action has its own handler.
    private fun onSearchEvent(event: GlobalSearchEvent.Search) {
        val preferences = services.preferences

        when (event) {
            is GlobalSearchEvent.SearchTextChanged -> {
                _state.update { it.copy(searchText = event.text, isHistoryOpen = event.text.isBlank()) }
            }

            GlobalSearchEvent.SearchSubmitted -> {
                submit()
            }

            is GlobalSearchEvent.RetryRequested -> {
                retry(event.sourceId)
            }

            GlobalSearchEvent.PinnedOnlyToggled -> {
                preferences.onlySearchPinned().run { set(!get()) }
            }

            GlobalSearchEvent.OnlyWithResultsToggled -> {
                preferences.onlySearchWithResults().run { set(!get()) }
            }

            is GlobalSearchEvent.Category -> {
                categories.onEvent(event.event)
            }

            GlobalSearchEvent.ExtensionFilterCleared -> {
                extension.value = null
            }

            is GlobalSearchEvent.ContentTypeSelected -> {
                preferences.sourceContentType().set(event.contentType.preferenceValue)
            }

            is GlobalSearchEvent.SourceOpened -> {
                openSource(event.sourceId)
            }

            is GlobalSearchEvent.HistoryEntryClicked -> {
                runHistoryEntry(event.entry)
            }

            is GlobalSearchEvent.HistoryEntryRemoved -> {
                services.history.remove(event.entry)
            }

            GlobalSearchEvent.HistoryCleared -> {
                services.history.clearRecent()
            }
        }
    }

    private fun onEntriesEvent(event: GlobalSearchEvent.Entries) {
        when (event) {
            is GlobalSearchEvent.EntryClicked -> {
                launchSafely {
                    services.library.remember(event.item)
                    _state.update { it.copy(openedEntry = event.item.key) }
                }
            }

            GlobalSearchEvent.EntryOpened -> {
                _state.update { it.copy(openedEntry = null) }
            }

            is GlobalSearchEvent.EntryLongClicked -> {
                longClick(event)
            }

            GlobalSearchEvent.RemovalConfirmed -> {
                confirmRemoval()
            }

            GlobalSearchEvent.RemovalDismissed -> {
                _state.update { it.copy(removal = null) }
            }

            GlobalSearchEvent.RemovalUndone -> {
                removal.taken()?.let { snapshot -> launchSafely { services.library.restore(snapshot) } }
            }

            is GlobalSearchEvent.CategoriesPicked -> {
                pickCategories(event.names)
            }

            GlobalSearchEvent.CategoryPickDismissed -> {
                _state.update { it.copy(categoryPick = null) }
            }

            GlobalSearchEvent.NoticeShown -> {
                removal.settle()
                _state.update { it.copy(notice = null) }
            }
        }
    }

    private fun submit() {
        val query = _state.value.searchText.trim()

        record(query = query, filters = emptyList(), sourceId = null)
        search(GlobalSearchRequest(query = query), searchText = query)
    }

    // J2K runs a remembered search with its filters; a recent one moves to the top of the history again.
    private fun runHistoryEntry(entry: SearchHistoryEntry) {
        if (entry.name == null) record(query = entry.query, filters = entry.filters, sourceId = entry.sourceId)

        search(
            request =
                GlobalSearchRequest(
                    query = entry.query,
                    filters = entry.filters,
                    filtersSourceId = entry.sourceId,
                ),
            searchText = entry.query,
        )
    }

    private fun search(
        request: GlobalSearchRequest,
        searchText: String,
    ) {
        val isSame = request == _state.value.request

        _state.update { it.copy(request = request, searchText = searchText, isHistoryOpen = false) }

        // J2K's `search` does nothing when the query and filters did not change.
        if (!isSame) run()
    }

    private fun record(
        query: String,
        filters: List<SavedFilter>,
        sourceId: Long?,
    ) {
        val preferences = services.preferences
        val isIncognito =
            preferences.incognitoMode().get() ||
                sourceId?.let { id -> services.sources.packageOf(id) in preferences.incognitoExtensions().get() } ==
                true

        if (!isIncognito) services.history.record(query = query, filters = filters, sourceId = sourceId)
    }

    private fun run() {
        val request = _state.value.request

        session.cancel()
        session = newSession()
        _state.update { state ->
            state.copy(
                rows =
                    if (request.isEmpty) {
                        emptyList()
                    } else {
                        targets.map { target ->
                            GlobalSearchRow(
                                source = target.source,
                                isPinned = target.isPinned,
                                webUrl = target.catalog.webUrl,
                            )
                        }
                    },
            )
        }

        if (request.isEmpty) return

        session.launch {
            coordinator.search(targets = targets, request = request).collect { result -> publish(result) }
        }
    }

    private fun retry(sourceId: Long) {
        val target = targets.find { candidate -> candidate.source.id == sourceId } ?: return
        val request = _state.value.request

        _state.update { state ->
            state.copy(
                rows =
                    state.rows.map { row ->
                        if (row.source.id == sourceId) row.copy(status = GlobalSearchRowStatus.Loading) else row
                    },
            )
        }

        session.launch { publish(coordinator.search(target = target, request = request)) }
    }

    private fun publish(result: GlobalSearchResult) {
        _state.update { state -> state.copy(rows = state.rows.withResult(result = result, libraryKeys = libraryKeys)) }
    }

    private fun openSource(sourceId: Long) {
        val source = targets.find { target -> target.source.id == sourceId }?.source ?: return

        services.preferences.recordSourceUse(source = source, sources = services.sources, nowMillis = clock.now())
    }

    private fun longClick(event: GlobalSearchEvent.EntryLongClicked) {
        if (event.item.key in libraryKeys) {
            _state.update { it.copy(removal = event.item) }
        } else {
            launchSafely {
                val picks = services.library.add(listOf(event.item))

                if (picks == null) removal.forget(setOf(event.item.key))

                _state.update { state ->
                    if (picks == null) {
                        state.copy(notice = SourceNotice.ADDED)
                    } else {
                        state.copy(categoryPick = SourceCategoryPick(items = listOf(event.item), picks = picks))
                    }
                }
            }
        }
    }

    private fun confirmRemoval() {
        val item = _state.value.removal ?: return

        _state.update { it.copy(removal = null) }
        launchSafely {
            removal.remove(setOf(item.key))
            _state.update { it.copy(notice = SourceNotice.REMOVED, removals = it.removals + 1) }
        }
    }

    private fun pickCategories(names: Set<String>) {
        val pick = _state.value.categoryPick ?: return

        _state.update { it.copy(categoryPick = null) }
        launchSafely {
            services.library.addTo(items = pick.items, names = names)
            removal.forget(pick.items.mapTo(mutableSetOf()) { item -> item.key })
            _state.update { it.copy(notice = SourceNotice.ADDED) }
        }
    }

    // Toggling Pinned only or the content type changes the sources asked, which runs the search again over them.
    private fun watchSources() {
        val preferences = services.preferences

        val picked =
            combine(
                flow = services.sources.sources,
                flow2 = preferences.browseSettings(),
                flow3 = preferences.onlySearchPinned().changes(),
                flow4 = categories.activeIds,
                flow5 = extension,
            ) { sources, settings, isPinnedOnly, categoryIds, pkgName ->
                val limited = settings.copy(categoryIds = categoryIds)
                // J2K asks every enabled source when the extension is not installed.
                val own = pkgName?.let { name -> ofExtension(sources = sources, settings = settings, pkgName = name) }

                Picked(
                    sources =
                        if (own != null && own.sources.isNotEmpty()) {
                            own
                        } else {
                            GlobalSearchSources.pick(sources = sources, settings = limited, isPinnedOnly = isPinnedOnly)
                        },
                    pinnedIds = settings.pinnedIds,
                    isPinnedOnly = isPinnedOnly,
                    contentType = settings.contentType,
                    extensionName = own?.sources?.firstOrNull()?.name,
                )
            }.distinctUntilChanged()
                .catch { error ->
                    logger.log(Level.WARNING, "Global search sources failed to load", error)
                    emit(Picked())
                }

        viewModelScope.launch { picked.collect { sources -> onPicked(sources) } }
    }

    private fun ofExtension(
        sources: List<BrowseSource>,
        settings: BrowseSourcesSettings,
        pkgName: String,
    ): GlobalSearchSources =
        GlobalSearchSources.ofExtension(
            sources = sources,
            settings = settings,
            extensionSourceIds =
                sources
                    .map { source -> source.id }
                    .filterTo(mutableSetOf()) { id -> services.sources.packageOf(id) == pkgName },
        )

    private fun onPicked(picked: Picked) {
        val previousIds = targets.map { target -> target.source.id }

        targets =
            picked.sources.sources.mapNotNull { source ->
                services.catalogs.catalog(source.id)?.let { catalog ->
                    GlobalSearchTarget(
                        source = source,
                        catalog = catalog,
                        isPinned = source.id.toString(radix = 10) in picked.pinnedIds,
                    )
                }
            }

        _state.update { state ->
            state.copy(
                isLoadingSources = false,
                isPinnedOnly = picked.isPinnedOnly,
                contentType = picked.contentType,
                isShowingContentTypeFilter = picked.sources.isShowingContentTypeFilter,
                extensionName = picked.extensionName,
            )
        }

        if (previousIds != targets.map { target -> target.source.id } || _state.value.rows.isEmpty()) run()
    }

    private fun watchLibrary() {
        viewModelScope.launch {
            services.library.keys().collect { keys ->
                libraryKeys = keys
                _state.update { state -> state.copy(rows = state.rows.withLibrary(keys)) }
            }
        }
    }

    private fun watchSettings() {
        val preferences = services.preferences

        viewModelScope.launch {
            categories.state
                .catch { error -> logger.log(Level.WARNING, "Source categories failed to load", error) }
                .collect { category -> _state.update { it.copy(category = category) } }
        }

        viewModelScope.launch {
            combine(
                flow = preferences.hideInLibraryItems().changes(),
                flow2 = preferences.showDuplicateInLibraryItems().changes(),
                flow3 = services.library.titles(),
            ) { isHidden, isBadgeShown, titles ->
                _state.update { state ->
                    state
                        .copy(
                            isInLibraryHidden = isHidden,
                            isDuplicateBadgeShown = isBadgeShown,
                            libraryTitles = titles,
                        )
                }
            }.collect()
        }

        viewModelScope.launch {
            services.preferences.onlySearchWithResults().changes().collect { isOnly ->
                _state.update { it.copy(isOnlyWithResults = isOnly) }
            }
        }

        viewModelScope.launch {
            icons.icons
                .catch { error -> logger.log(Level.WARNING, "Source icons failed to load", error) }
                .collect { urls -> _state.update { it.copy(icons = urls) } }
        }

        viewModelScope.launch {
            services.history.lists(sourceId = null).collect { lists -> _state.update { it.copy(history = lists) } }
        }
    }

    private fun newSession(): CoroutineScope =
        CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext[Job]))

    // The library may fail on a broken database; the screen stays usable.
    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception, // Logged; the user can try again.
            ) {
                logger.log(Level.WARNING, "A library change from global search failed", error)
            }
        }
    }

    private data class Picked(
        val sources: GlobalSearchSources =
            GlobalSearchSources(sources = emptyList(), isShowingContentTypeFilter = false),
        val pinnedIds: Set<String> = emptySet(),
        val isPinnedOnly: Boolean = false,
        val contentType: SourceContentType = SourceContentType.ALL,
        val extensionName: String? = null,
    )
}
