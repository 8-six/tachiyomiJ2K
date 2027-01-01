package eu.kanade.tachiyomi.feature.browse.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.tachiyomi.core.ui.state.WebViewReturnRetry
import eu.kanade.tachiyomi.domain.catalog.CatalogEvent
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogRequest
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.domain.catalog.reduce
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's BrowseSourcePresenter: Popular, Latest and search over one source, a page at a time. A new request cancels the
 * page in flight, so a late page of an old request never lands in the new list.
 */
@Suppress("TooManyFunctions") // One handler per event family plus the pager steps they share.
class SourceViewModel(
    private val sourceId: Long,
    isLatest: Boolean,
    private val services: SourceServices,
    /** A search to open with, from global search; its filters fit this source as a remembered search's do. */
    initialSearch: SearchHistoryEntry? = null,
) : ViewModel() {
    private val catalog: SourceCatalog? = services.catalogs.catalog(sourceId)
    private val _state = MutableStateFlow(opened(sourceId = sourceId, catalog = catalog, isLatest = isLatest))
    private val logger = Logger.getLogger(SourceViewModel::class.java.name)
    private var loadJob: Job? = null
    private val removal = LibraryRemoval(services.library)
    private val webViewRetry = WebViewReturnRetry()

    val state: StateFlow<SourceUiState> = _state.asStateFlow()

    init {
        if (catalog != null) {
            viewModelScope.launch {
                val defaults = catalog.defaultFilters()

                _state.update { state ->
                    state.copy(isOpening = false, defaultFilters = defaults, appliedFilters = defaults)
                }

                val hasRun = initialSearch?.let { search -> runHistoryEntry(entry = search, isRecorded = false) }

                if (hasRun != true) restart()
            }

            watchLibrary()
            watchLibraryTitles()
            watchSettings()
        }
    }

    override fun onCleared() {
        removal.settle()
    }

    fun onEvent(event: SourceEvent) {
        when (event) {
            is SourceEvent.Results -> onResultsEvent(event)
            is SourceEvent.Filters -> onFiltersEvent(event)
            is SourceEvent.Entries -> onEntriesEvent(event)
            is SourceEvent.WebView -> onWebViewEvent(event)
        }
    }

    private fun onWebViewEvent(event: SourceEvent.WebView) {
        when (event) {
            SourceEvent.WebViewOpened -> webViewRetry.onOpened()
            SourceEvent.Resumed -> if (webViewRetry.onReturned() && _state.value.load is CatalogLoad.Failed) retry()
        }
    }

    private fun onResultsEvent(event: SourceEvent.Results) {
        when (event) {
            SourceEvent.PopularSelected -> base(isLatest = false)
            SourceEvent.LatestSelected -> base(isLatest = true)
            SourceEvent.SearchFocused -> _state.update { it.copy(isHistoryOpen = true) }
            SourceEvent.HistoryClosed -> _state.update { it.copy(isHistoryOpen = false) }
            is SourceEvent.SearchTextChanged -> changeSearchText(event.text)
            SourceEvent.SearchSubmitted -> submitSearch()
            SourceEvent.NextPageRequested -> page(CatalogEvent.NextPageRequested)
            SourceEvent.RetryRequested -> retry()
            is SourceEvent.LayoutPicked -> pickLayout(event.layout)
        }
    }

    private fun onFiltersEvent(event: SourceEvent.Filters) {
        when (event) {
            SourceEvent.FilterSheetOpened -> {
                _state.update { it.copy(draftFilters = it.appliedFilters) }
            }

            SourceEvent.SavedSearchesOpened -> {
                _state.update { it.copy(draftFilters = null, isHistoryOpen = true).withSearchText("") }
                clearQuery()
            }

            is SourceEvent.FilterChanged -> {
                _state.update {
                    it.copy(draftFilters = it.draftFilters?.replaced(event.path, event.filter))
                }
            }

            SourceEvent.FiltersReset -> {
                _state.update { it.copy(draftFilters = it.defaultFilters) }
            }

            SourceEvent.FiltersApplied -> {
                applyFilters()
            }

            is SourceEvent.HistoryEntryClicked -> {
                runHistoryEntry(event.entry)
            }

            is SourceEvent.HistoryEntryRemoved -> {
                services.history.remove(event.entry)
            }

            SourceEvent.HistoryCleared -> {
                services.history.clearRecent()
            }

            SourceEvent.SaveSearchOpened -> {
                _state.update { it.copy(saveDraft = searchDraft(it)) }
            }

            is SourceEvent.SearchSaved -> {
                saveSearch(event)
            }

            SourceEvent.SaveSearchDismissed -> {
                _state.update { it.copy(saveDraft = null) }
            }
        }
    }

    private fun onEntriesEvent(event: SourceEvent.Entries) {
        when (event) {
            is SourceEvent.EntryClicked -> {
                launchSafely {
                    services.library.remember(event.item)
                    _state.update { it.copy(openedEntry = event.item.key) }
                }
            }

            SourceEvent.EntryOpened -> {
                _state.update { it.copy(openedEntry = null) }
            }

            is SourceEvent.EntryLongClicked -> {
                longClick(event)
            }

            SourceEvent.RemovalConfirmed -> {
                confirmRemoval()
            }

            SourceEvent.RemovalDismissed -> {
                _state.update { it.copy(removal = null) }
            }

            SourceEvent.RemovalUndone -> {
                removal.taken()?.let { snapshot -> launchSafely { services.library.restore(snapshot) } }
            }

            is SourceEvent.CategoriesPicked -> {
                pickCategories(event.names)
            }

            SourceEvent.CategoryPickDismissed -> {
                _state.update { it.copy(categoryPick = null) }
            }

            SourceEvent.NoticeShown -> {
                removal.settle()
                _state.update { it.copy(notice = null) }
            }
        }
    }

    private fun base(isLatest: Boolean) {
        val current = _state.value

        if (current.isLatest == isLatest && !current.isFiltered) return

        _state.update { state ->
            state.withSearchText("").copy(
                isLatest = isLatest && state.hasLatest,
                query = "",
                isHistoryOpen = false,
                appliedFilters = state.defaultFilters,
            )
        }

        restart()
    }

    private fun changeSearchText(text: String) {
        _state.update { it.copy(searchText = text) }

        if (text.isEmpty()) clearQuery()
    }

    // As J2K's closing the search, an emptied field runs the list again without the query, and does not record it.
    private fun clearQuery() {
        if (_state.value.query.isBlank()) return

        _state.update { it.copy(query = "") }
        restart()
    }

    private fun submitSearch() {
        val current = _state.value
        val query = current.searchText.trim()

        record(query = query, filters = current.appliedFilters.diffFrom(current.defaultFilters))
        _state.update { it.copy(query = query, isHistoryOpen = false).withSearchText(query) }

        if (query != current.query) restart()
    }

    private fun applyFilters() {
        val current = _state.value
        val draft = current.draftFilters ?: return

        _state.update { it.copy(draftFilters = null) }

        if (draft == current.appliedFilters) return

        record(query = current.query, filters = draft.diffFrom(current.defaultFilters))
        _state.update { it.copy(appliedFilters = draft) }
        restart()
    }

    // Runs a remembered search; false when it has nothing this source can run, which J2K reports instead.
    private fun runHistoryEntry(
        entry: SearchHistoryEntry,
        isRecorded: Boolean = true,
    ): Boolean {
        val current = _state.value
        val (filters, result) = entry.filters.applyTo(current.defaultFilters, isStrict = entry.sourceId == sourceId)
        val isRunnable = result != FilterApplyResult.NONE || entry.query.isNotBlank()

        if (isRunnable) {
            // A recent search moves to the top when it runs again; a saved one keeps its place.
            if (isRecorded && entry.name == null) record(query = entry.query, filters = entry.filters)

            _state.update { state ->
                state.withSearchText(entry.query).copy(
                    query = entry.query,
                    isHistoryOpen = false,
                    appliedFilters = filters,
                    notice = SourceNotice.SOME_FILTERS_NOT_APPLIED.takeIf { result != FilterApplyResult.ALL },
                )
            }

            restart()
        } else {
            _state.update { it.copy(notice = SourceNotice.NO_FILTERS_APPLIED) }
        }

        return isRunnable
    }

    private fun searchDraft(state: SourceUiState): SearchHistoryEntry =
        SearchHistoryEntry(
            id = 0L,
            query = state.query,
            filters = (state.draftFilters ?: state.appliedFilters).diffFrom(state.defaultFilters),
            sourceId = sourceId,
        )

    private fun saveSearch(event: SourceEvent.SearchSaved) {
        val draft = _state.value.saveDraft ?: return

        if (event.name.isNotBlank()) {
            services.history.save(draft = draft, name = event.name, isOnAllSources = event.isOnAllSources)
        }

        _state.update { it.copy(saveDraft = null) }
    }

    private fun record(
        query: String,
        filters: List<SavedFilter>,
    ) {
        val preferences = services.preferences
        val isIncognito =
            preferences.incognitoMode().get() ||
                services.sources.packageOf(sourceId) in preferences.incognitoExtensions().get()

        if (!isIncognito) services.history.record(query = query, filters = filters, sourceId = sourceId)
    }

    private fun longClick(event: SourceEvent.EntryLongClicked) {
        val isInLibrary =
            _state.value.catalog
                ?.libraryKeys
                .orEmpty()
                .contains(event.item.key)

        if (isInLibrary) {
            _state.update { it.copy(removal = event.item) }
        } else {
            launchSafely {
                val names = services.library.add(event.item)

                if (names == null) removal.forget(event.item.key)

                _state.update { state ->
                    if (names == null) {
                        state.copy(notice = SourceNotice.ADDED)
                    } else {
                        state.copy(categoryPick = SourceCategoryPick(item = event.item, names = names))
                    }
                }
            }
        }
    }

    private fun confirmRemoval() {
        val item = _state.value.removal ?: return

        _state.update { it.copy(removal = null) }
        launchSafely {
            removal.remove(item.key)
            _state.update { it.copy(notice = SourceNotice.REMOVED, removals = it.removals + 1) }
        }
    }

    private fun pickCategories(names: Set<String>) {
        val pick = _state.value.categoryPick ?: return

        _state.update { it.copy(categoryPick = null) }
        launchSafely {
            services.library.addTo(item = pick.item, names = names)
            removal.forget(pick.item.key)
            _state.update { it.copy(notice = SourceNotice.ADDED) }
        }
    }

    private fun restart() {
        val current = _state.value
        val source = catalog ?: return
        val request = CatalogRequest(sourceId = sourceId, kind = source.kind, section = current.section)

        loadJob?.cancel()
        _state.update { state -> state.copy(catalog = state.catalog?.reduce(CatalogEvent.RequestChanged(request))) }
        loadPending()
    }

    private fun retry() = page(CatalogEvent.RetryRequested)

    private fun page(event: CatalogEvent) {
        _state.update { state -> state.copy(catalog = state.catalog?.reduce(event)) }
        loadPending()
    }

    private fun loadPending() {
        val current = _state.value
        val loading = current.catalog?.load as? CatalogLoad.Loading
        val source = catalog

        if (loading == null || source == null || loadJob?.isActive == true) return

        val section = current.section
        val filters = current.appliedFilters

        loadJob =
            viewModelScope.launch {
                val event =
                    try {
                        CatalogEvent.PageLoaded(
                            page = loading.page,
                            result = source.page(section = section, page = loading.page, filters = filters),
                        )
                    } catch (error: CancellationException) {
                        throw error
                    } catch (
                        @Suppress("TooGenericExceptionCaught") error: Exception, // A source can throw anything.
                    ) {
                        logger.log(Level.WARNING, "Page ${loading.page} of source $sourceId failed", error)
                        CatalogEvent.PageFailed(
                            page = loading.page,
                            message = error.message.orEmpty(),
                            webIssue = source.webIssue(error),
                        )
                    }

                _state.update { state -> state.copy(catalog = state.catalog?.reduce(event)) }
            }
    }

    private fun watchLibrary() {
        viewModelScope.launch {
            services.library.keys(sourceId).collect { keys ->
                _state.update { state ->
                    state.copy(catalog = state.catalog?.reduce(CatalogEvent.LibraryChanged(keys)))
                }
            }
        }
    }

    private fun watchLibraryTitles() {
        viewModelScope.launch {
            services.library.titles().collect { titles -> _state.update { it.copy(libraryTitles = titles) } }
        }
    }

    private fun pickLayout(layout: SourceLayout?) {
        val preference = services.preferences.sourceLayouts()
        val others = decodeSourceLayouts(preference.get()) - sourceId

        preference.set(encodeSourceLayouts(if (layout == null) others else others + (sourceId to layout)))
    }

    private fun watchSettings() {
        val preferences = services.preferences

        viewModelScope.launch {
            combine(
                flow = preferences.libraryLayout().changes(),
                flow2 = preferences.sourceLayouts().changes(),
                flow3 = preferences.gridSize().changes(),
                flow4 = preferences.outlineOnCovers().changes(),
                flow5 = preferences.hideInLibraryItems().changes(),
            ) { libraryLayout, sourceLayouts, gridSize, isOutlined, isHidden ->
                val own = decodeSourceLayouts(sourceLayouts)[sourceId]

                SourceDisplay(
                    layout = SourceLayout.fromStored(libraryLayout).orOwn(own),
                    ownLayout = own,
                    gridSize = gridSize,
                    isOutlined = isOutlined,
                    isInLibraryHidden = isHidden,
                )
            }.combine(preferences.showDuplicateInLibraryItems().changes()) { display, isBadgeShown ->
                display.copy(isDuplicateBadgeShown = isBadgeShown)
            }.combine(preferences.compactGridAuthors().changes()) { display, isAuthorShown ->
                display.copy(isCompactAuthorShown = isAuthorShown)
            }.collect { display -> _state.update { it.copy(display = display) } }
        }

        viewModelScope.launch {
            services.history.lists(sourceId).collect { lists -> _state.update { it.copy(history = lists) } }
        }
    }

    // The library and the source may fail on a broken database or extension; the screen stays usable.
    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (
                @Suppress("TooGenericExceptionCaught") error: Exception, // Logged; the user can try again.
            ) {
                logger.log(Level.WARNING, "A library change from source $sourceId failed", error)
            }
        }
    }

    private companion object {
        fun opened(
            sourceId: Long,
            catalog: SourceCatalog?,
            isLatest: Boolean,
        ): SourceUiState =
            if (catalog == null) {
                SourceUiState(isOpening = false, isUnavailable = true)
            } else {
                SourceUiState(
                    title = catalog.name,
                    hasLatest = catalog.hasLatest,
                    isConfigurable = catalog.isConfigurable,
                    isLocal = catalog.isLocal,
                    webUrl = catalog.webUrl,
                    isLatest = isLatest && catalog.hasLatest,
                    catalog = CatalogState(request = CatalogRequest(sourceId = sourceId, kind = catalog.kind)),
                )
            }
    }
}

private fun SourceUiState.withSearchText(text: String): SourceUiState =
    copy(searchText = text, searchTextSets = searchTextSets + 1)
