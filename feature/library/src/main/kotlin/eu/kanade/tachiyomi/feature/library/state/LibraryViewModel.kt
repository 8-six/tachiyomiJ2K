package eu.kanade.tachiyomi.feature.library.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.library.LibraryDefaultDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.logging.Level
import java.util.logging.Logger

// Focused helpers; flow failures become typed state errors; one injected port per data source.
@Inject
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions", "TooGenericExceptionCaught", "LongParameterList")
class LibraryViewModel(
    preferences: Preferences,
    private val library: LibraryRepository,
    private val categories: CategoryRepository,
    private val editing: LibraryEditingRepository,
    private val importer: LibraryBackupImporter,
    downloads: LibraryDownloads,
    private val updates: LibraryUpdateStarter,
    private val links: LibraryLinks,
    tracking: TrackProgressSync,
    @param:LibraryDefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val updateRun: LibraryUpdateRun = LibraryUpdateRun.None,
    private val trackers: LibraryTrackers = LibraryTrackers { emptyList() },
) : ViewModel() {
    private val adapter = LibraryPreferencesAdapter(preferences)
    private val subcategories = preferences.includeSubcategoryManga()
    internal val visibility = LibraryVisibility()
    private val bulk = LibraryBulkActions(editing = editing, downloads = downloads, tracking = tracking)
    private val _state = MutableStateFlow(LibraryUiState())
    private val events = Channel<LibraryEvent>(Channel.UNLIMITED)
    private val logger: Logger = Logger.getLogger(LibraryViewModel::class.java.name)
    private var preferencesJob: Job? = null
    private var entriesJob: Job? = null
    private var isSearchSuggestionChecked = false
    private var updateNoticeId = 0L

    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            for (event in events) {
                processEvent(event)
            }
        }

        _state.value = _state.value.copy(trackers = trackers.loggedIn())
        startCollectors()
        viewModelScope.launch {
            updateRun.request.collect { request -> reduceState(LibraryEvent.UpdateRunChanged(request)) }
        }
    }

    fun onEvent(event: LibraryEvent) {
        events.trySend(event)
    }

    private fun startCollectors() {
        startPreferenceCollector()
        startEntriesCollector()
    }

    private fun startPreferenceCollector() {
        preferencesJob?.cancel()
        preferencesJob =
            viewModelScope.launch {
                try {
                    adapter
                        .changes()
                        .conflate()
                        .collect { events.send(LibraryEvent.PreferencesChanged) }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logFailure(type = LibraryLoadError.PREFERENCES, throwable = error)
                    events.trySend(LibraryEvent.LoadFailed(LibraryLoadError.PREFERENCES))
                }
            }
    }

    private fun startEntriesCollector() {
        entriesJob?.cancel()
        entriesJob =
            viewModelScope.launch {
                try {
                    // The rows come from a different read when J2K's subcategory option changes.
                    val inclusion =
                        subcategories.changes().onStart { emit(subcategories.get()) }.distinctUntilChanged()
                    // Null while no screen shows the library, which stops the stream.
                    val entries =
                        combine(flow = inclusion, flow2 = visibility.shown) { included, isShown ->
                            included.takeIf { isShown }
                        }.flatMapLatest { included ->
                            included?.let { library.getLibraryEntriesStream(includeSubcategories = it) }
                                ?: emptyFlow()
                        }

                    entries.collect { loaded -> events.send(LibraryEvent.StreamEntries(loaded)) }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
                    events.trySend(LibraryEvent.LoadFailed(LibraryLoadError.LIBRARY))
                }
            }
    }

    private suspend fun processEvent(event: LibraryEvent) {
        when (event) {
            is LibraryEvent.ImportEvent -> processImport(event)
            is LibraryEvent.LoadEvent -> processLoad(event)
            is LibraryEvent.PreferencesEvent -> processPreferences(event)
            is LibraryEvent.SelectionEvent -> processSelection(event)
            is LibraryEvent.SearchEvent -> processSearch(event)
            is LibraryEvent.QueryEvent -> processQuery(event)
            is LibraryEvent.DisplayEvent -> processDisplay(event)
            is LibraryEvent.CollapseEvent -> processCollapse(event)
            is LibraryEvent.BulkEvent -> reduceState(event)
            is LibraryEvent.ActionEvent -> processAction(event)
            is LibraryEvent.UpdateEvent -> processUpdate(event)
            is LibraryEvent.NavigationEvent -> Unit
        }
    }

    // J2K hides the pull's spinner at once and tells what the update covers in a snackbar.
    private suspend fun processUpdate(event: LibraryEvent.UpdateEvent) {
        val state = _state.value
        val pick =
            when (event) {
                is LibraryEvent.UpdateRunChanged -> null
                LibraryEvent.UpdateRequested -> state.pulledUpdate()
                is LibraryEvent.SectionUpdateRequested -> state.sectionUpdate(key = event.section, name = event.name)
            } ?: return
        val isQueued = updates.start(pick.request)

        reduceState(
            LibraryEvent.NoticePosted(
                LibraryNotice.UpdateStarted(id = ++updateNoticeId, name = pick.name, isQueued = isQueued),
            ),
        )
    }

    private suspend fun processAction(event: LibraryEvent.ActionEvent) {
        when (event) {
            is LibraryEvent.SelectionMarkedRead -> {
                runBulk { keys -> bulk.markRead(keys = keys, isRead = event.isRead) }
            }

            is LibraryEvent.SelectionCategoriesSet -> {
                if (!event.change.isEmpty) {
                    runBulk { keys -> bulk.setCategories(keys = keys, change = event.change, movedTo = event.movedTo) }
                }
            }

            is LibraryEvent.CategoryCreated -> {
                runAction {
                    if (editing.createCategory(name = event.key.name, kind = event.key.kind)) refreshEntries()
                }
            }

            is LibraryEvent.SelectionRemoved -> {
                runBulk { keys -> bulk.remove(keys = keys, isFromLibrary = event.isFromLibrary) }
            }

            LibraryEvent.SelectionDownloaded -> {
                runBulk { keys -> bulk.downloadUnread(keys) }
            }

            is LibraryEvent.EditEvent -> {
                processEdit(event)
            }

            // An update's notice counts its own ids, so it never reaches the bulk actions.
            is LibraryEvent.NoticeUndone -> {
                reduceState(event)

                if (event.notice is LibraryNotice.UpdateStarted) {
                    updates.stop()
                } else {
                    runAction { bulk.undo(event.notice) }
                }
            }

            is LibraryEvent.NoticeDismissed -> {
                reduceState(event)

                if (event.notice !is LibraryNotice.UpdateStarted) runAction { bulk.dismiss(event.notice) }
            }

            is LibraryEvent.NoticePosted -> {
                reduceState(event)
            }
        }
    }

    private suspend fun processEdit(event: LibraryEvent.EditEvent) {
        when (event) {
            LibraryEvent.SelectionEditClicked -> {
                openBulkEdit()
            }

            is LibraryEvent.SelectionEdited -> {
                reduceState(event)
                val sourceNames = _state.value.selectedSourceNames()

                if (!event.edit.isEmpty) {
                    runBulk { keys -> bulk.edit(keys = keys, edit = event.edit, sourceNames = sourceNames) }
                }
            }

            LibraryEvent.SelectionShared -> {
                runAction { share() }
            }

            is LibraryEvent.BulkEditOpened,
            is LibraryEvent.BulkEditChanged,
            LibraryEvent.BulkEditDismissed,
            is LibraryEvent.ShareReady,
            LibraryEvent.ShareHandled,
            -> {
                reduceState(event)
            }
        }
    }

    // J2K's bulk edit opens only while every picked work is online.
    private suspend fun openBulkEdit() {
        val state = _state.value

        if (state.isBulkEditable) {
            runAction {
                val edit = editing.bulk.editState(keys = state.selectedKeys, sourceNames = state.selectedSourceNames())

                reduceState(
                    LibraryEvent.BulkEditOpened(libraryBulkEditForm(count = state.selectedKeys.size, state = edit)),
                )
            }
        }
    }

    // J2K shares one address a line, skipping works whose source gives none.
    private suspend fun share() {
        val urls = _state.value.onlineSelectedKeys().mapNotNull { key -> links.workUrl(key) }

        if (urls.isNotEmpty()) reduceState(LibraryEvent.ShareReady(urls.joinToString(separator = "\n")))
    }

    private suspend fun runBulk(action: suspend (Set<WorkKey>) -> LibraryNotice) {
        val keys = _state.value.selectedKeys

        if (keys.isNotEmpty()) {
            runAction { reduceState(LibraryEvent.NoticePosted(action(keys))) }
        }
    }

    // A failed bulk write keeps the selection, so the action can be tried again.
    private suspend fun runAction(action: suspend () -> Unit) {
        try {
            action()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
        }
    }

    private suspend fun processImport(event: LibraryEvent.ImportEvent) {
        when (event) {
            is LibraryEvent.ImportPicked -> {
                reduceState(event)
                importBackup(event.uri)
            }

            LibraryEvent.ImportStatusDismissed -> {
                reduceState(event)
            }

            is LibraryEvent.ImportFinished -> {
                reduceState(event)
            }
        }
    }

    private suspend fun processLoad(event: LibraryEvent.LoadEvent) {
        when (event) {
            is LibraryEvent.LoadFailed -> {
                reduceState(event)
            }

            LibraryEvent.RetryRequested -> {
                reduceState(event)
                restartAndRefresh()
            }

            LibraryEvent.Resumed -> {
                // A login or logout elsewhere changes the trackers the filter offers.
                val loggedIn = trackers.loggedIn()
                val current = _state.value
                val trackerId = current.filter.trackerId
                val isGone = trackerId != null && loggedIn.none { it.id == trackerId }
                val filter = if (isGone) current.filter.copy(trackerId = null) else current.filter

                // A tracker that logged out no longer narrows the filter to its titles.
                _state.value = current.copy(trackers = loggedIn, filter = filter)

                val state = reduceState(event)

                if (preferencesJob?.isActive == true && entriesJob?.isActive == true && state.error == null) {
                    refreshEntries()
                } else {
                    restartAndRefresh()
                }
            }

            is LibraryEvent.DataLoaded -> {
                reduceState(event)
            }

            is LibraryEvent.StreamEntries -> {
                loadEntries { event.entries }
                refreshSearchSuggestion(event.entries)
            }
        }
    }

    private suspend fun processPreferences(event: LibraryEvent.PreferencesEvent) {
        when (event) {
            LibraryEvent.PreferencesChanged -> {
                reloadPreferences()
            }

            LibraryEvent.FilterTutorialDismissed -> {
                val state = reduceState(event)

                adapter.setFilterTutorialShown(state.isFilterTutorialShown)
            }

            is LibraryEvent.PreferencesLoaded -> {
                reduceState(event)
            }
        }
    }

    private suspend fun processSelection(event: LibraryEvent.SelectionEvent) {
        when (event) {
            is LibraryEvent.KindSelected -> {
                reduceState(event)
                reloadPreferences()
            }

            is LibraryEvent.CategorySelected -> {
                val state = reduceState(event)

                if (state.scope == null) persistCategorySelection(state)
            }

            is LibraryEvent.ScopeOpened -> {
                reduceState(event)
            }
        }
    }

    private suspend fun processSearch(event: LibraryEvent.SearchEvent) {
        when (event) {
            is LibraryEvent.SearchQueryChanged -> {
                reduceState(event)
            }

            is LibraryEvent.SearchSubmitted -> {
                reduceState(event)
            }

            LibraryEvent.SearchCleared -> {
                reduceState(event)
            }

            LibraryEvent.SearchHistoryCleared -> {
                reduceState(event)
            }

            is LibraryEvent.SearchSuggestionChanged -> {
                val state = reduceState(event)

                adapter.setSearchSuggestion(state.searchSuggestion)
            }
        }
    }

    private suspend fun processQuery(event: LibraryEvent.QueryEvent) {
        when (event) {
            is LibraryEvent.FilterChanged,
            LibraryEvent.FilterReset,
            -> {
                val state = reduceState(event)

                adapter.setFilter(state.filter)
            }

            is LibraryEvent.FilterOrderChanged -> {
                val state = reduceState(event)

                adapter.setFilterOrder(state.filterOrder)
            }

            is LibraryEvent.SortingChanged -> {
                val state = reduceState(event)

                adapter.setSorting(state.sorting)
            }

            is LibraryEvent.CategorySortChanged -> {
                saveCategorySort(event)
            }

            is LibraryEvent.CategoryRearranged -> {
                rearrangeCategory(event)
            }

            is LibraryEvent.EntryMovedToCategory -> {
                moveToCategory(event)
            }

            is LibraryEvent.GroupingChanged -> {
                val state = reduceState(event)

                // J2K groups the filtered library for the visit only.
                if (state.scope == null) adapter.setGrouping(kind = state.selectedKind, grouping = state.grouping)
            }

            is LibraryEvent.BadgeSettingsChanged -> {
                val state = reduceState(event)

                adapter.setBadgeSettings(state.badgeSettings)
            }
        }
    }

    private suspend fun processDisplay(event: LibraryEvent.DisplayEvent) {
        val state = reduceState(event)

        when (event) {
            is LibraryEvent.CoverRatioChanged -> adapter.setCoverRatios(state.coverRatios)

            is LibraryEvent.CoverColorsChanged -> adapter.setCoverColors(state.coverColors)

            is LibraryEvent.DisplaySettingsChanged,
            is LibraryEvent.LayoutSelected,
            is LibraryEvent.GridSizeChanged,
            is LibraryEvent.UniformGridChanged,
            is LibraryEvent.StaggeredGridChanged,
            is LibraryEvent.OutlineOnCoversChanged,
            is LibraryEvent.CompactGridAuthorsChanged,
            is LibraryEvent.CategoryItemCountChanged,
            is LibraryEvent.ShowEmptyCategoriesFilteringChanged,
            is LibraryEvent.SearchSuggestionsChanged,
            is LibraryEvent.CollapsedDynamicAtBottomChanged,
            -> adapter.setDisplay(state.display)
        }
    }

    private suspend fun processCollapse(event: LibraryEvent.CollapseEvent) {
        // The filtered library does not fold its sections, as in J2K.
        if (_state.value.scope != null) return

        val state = reduceState(event)

        when (event) {
            is LibraryEvent.CategoryCollapsedToggled -> {
                adapter.setCollapsedCategories(state.collapsedCategoryIds)
            }

            is LibraryEvent.DynamicGroupCollapsedToggled -> {
                adapter.setCollapsedDynamicGroups(state.collapsedDynamicGroups)
            }

            is LibraryEvent.AllSectionsCollapsedChanged -> {
                persistCollapsedSections(state)
            }
        }
    }

    private suspend fun reduceState(event: LibraryEvent): LibraryUiState =
        withContext(defaultDispatcher) {
            val next = _state.value.reduce(event)

            _state.value = next
            next
        }

    private suspend fun reloadPreferences() {
        val current = _state.value
        val read = readPreferences(current.selectedKind) ?: return
        val content = current.content
        val mangaSelected = resolveSelection(read.mangaCategoryOrder, content?.mangaCategories.orEmpty())
        val novelSelected = resolveSelection(read.novelCategoryOrder, content?.novelCategories.orEmpty())

        reduceState(
            LibraryEvent.PreferencesLoaded(
                snapshot = read.snapshot,
                selectedMangaCategoryId = mangaSelected,
                selectedNovelCategoryId = novelSelected,
            ),
        )
    }

    // J2K picks the search hint when the library opens, at most every two hours.
    private suspend fun refreshSearchSuggestion(entries: List<LibraryEntry>) {
        if (isSearchSuggestionChecked) return

        isSearchSuggestionChecked = true

        try {
            withContext(defaultDispatcher) {
                val now = System.currentTimeMillis()

                if (adapter.isSearchSuggestionDue(now)) {
                    val suggestion = librarySearchSuggestion(entries = entries, random = searchSuggestionRandom(now))

                    adapter.saveSearchSuggestion(suggestion = suggestion, nowMillis = now)
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.PREFERENCES, throwable = error)
        }
    }

    private suspend fun saveCategorySort(event: LibraryEvent.CategorySortChanged) {
        val state = _state.value

        val tab = state.currentCategories.firstOrNull { category -> category.id == event.categoryId }

        if (tab == null) {
            if (event.categoryId == UNCATEGORIZED_CATEGORY_ID) saveDefaultCategorySort(event.sorting)

            return
        }

        val key = CategoryKey(kind = state.selectedKind, name = tab.name)
        val sortValue = event.sorting.sort.categoryValue(event.sorting.isAscending)

        try {
            val record = categories.getCategory(key) ?: return

            categories.saveCategory(key, record.copy(mangaSort = sortValue))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
        }
    }

    // As J2K does, drag and drop keeps the order on screen.
    private fun saveDefaultCategorySort(sorting: LibrarySorting) {
        val state = _state.value
        val stored =
            if (sorting.sort == LibrarySort.DRAG_AND_DROP) {
                val shown = state.sections.firstOrNull { section -> section.sortTarget() == UNCATEGORIZED_CATEGORY_ID }

                state.storedDefaultOrder(shown?.entries.orEmpty().map { entry -> entry.key })
            } else {
                sorting.sort.categoryValue(sorting.isAscending).toString()
            }

        adapter.setDefaultCategoryOrder(stored)
    }

    private suspend fun rearrangeCategory(event: LibraryEvent.CategoryRearranged) {
        if (event.categoryId == UNCATEGORIZED_CATEGORY_ID) {
            adapter.setDefaultCategoryOrder(_state.value.storedDefaultOrder(event.keys))

            return
        }

        val key = categoryKey(event.categoryId) ?: return

        try {
            // Only positions may change, which the entries stream does not see, so reload here.
            if (categories.rearrangeCategory(key = key, orderedWorkKeys = event.keys)) refreshEntries()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
        }
    }

    // J2K keeps the dragged order only in a category that is already in manual order. The default category is no
    // category row: a move to or from it only adds or removes the other one.
    private suspend fun moveToCategory(event: LibraryEvent.EntryMovedToCategory) {
        val from = categoryKey(event.fromCategoryId)
        val to = categoryKey(event.toCategoryId)
        val isFromMissing = from == null && event.fromCategoryId != UNCATEGORIZED_CATEGORY_ID
        val isToMissing = to == null && event.toCategoryId != UNCATEGORIZED_CATEGORY_ID

        if (isFromMissing || isToMissing) return

        try {
            if (editing.moveWork(key = event.key, from = from, to = to)) {
                keepMovedOrder(to = to, keys = event.keys)
                refreshEntries()
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
        }
    }

    private suspend fun keepMovedOrder(
        to: CategoryKey?,
        keys: List<WorkKey>,
    ) {
        if (to == null) {
            val isManual =
                _state.value.defaultCategoryOrder
                    .firstOrNull()
                    ?.isLetter() != true

            if (isManual) adapter.setDefaultCategoryOrder(_state.value.storedDefaultOrder(keys))
        } else if (categories.getCategory(to)?.mangaSort == null) {
            categories.rearrangeCategory(key = to, orderedWorkKeys = keys)
        }
    }

    private fun categoryKey(categoryId: Long): CategoryKey? {
        val state = _state.value
        val tab = state.currentCategories.firstOrNull { category -> category.id == categoryId } ?: return null

        return CategoryKey(kind = state.selectedKind, name = tab.name)
    }

    private suspend fun readPreferences(kind: MediaKind): PreferenceRead? =
        try {
            // Off the main thread: the stored sets are parsed here on every reload.
            withContext(defaultDispatcher) {
                PreferenceRead(
                    snapshot = adapter.read(kind),
                    mangaCategoryOrder = adapter.lastUsedCategoryOrder(MediaKind.MANGA),
                    novelCategoryOrder = adapter.lastUsedCategoryOrder(MediaKind.NOVEL),
                )
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.PREFERENCES, throwable = error)
            reduceState(LibraryEvent.LoadFailed(LibraryLoadError.PREFERENCES))
            null
        }

    private suspend fun restartAndRefresh() {
        startCollectors()
        refreshEntries()
    }

    private suspend fun refreshEntries() {
        loadEntries { library.getLibraryEntries(includeSubcategories = subcategories.get()) }
    }

    private suspend fun loadEntries(entriesProvider: suspend () -> List<LibraryEntry>) {
        val current = _state.value
        val read = readPreferences(current.selectedKind) ?: return

        try {
            val entries = entriesProvider()
            val enriched = library.enrichDisplayMetadata(entries)
            val mangaCategories = categories.getLibraryCategories(MediaKind.MANGA)
            val novelCategories = categories.getLibraryCategories(MediaKind.NOVEL)
            val mangaSelected = resolveSelection(read.mangaCategoryOrder, mangaCategories)
            val novelSelected = resolveSelection(read.novelCategoryOrder, novelCategories)
            val content =
                LibraryContentData(
                    entries = enriched,
                    mangaCategories = mangaCategories,
                    novelCategories = novelCategories,
                    isSmartMergeEnabled = read.snapshot.isSmartMergeEnabled,
                )

            reduceState(
                LibraryEvent.DataLoaded(
                    content = content,
                    snapshot = read.snapshot,
                    selectedMangaCategoryId = mangaSelected,
                    selectedNovelCategoryId = novelSelected,
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            logFailure(type = LibraryLoadError.LIBRARY, throwable = error)
            reduceState(LibraryEvent.LoadFailed(LibraryLoadError.LIBRARY))
        }
    }

    private fun persistCategorySelection(selected: LibraryUiState) {
        val categoryId = selected.selectedCategoryId
        val category = selected.currentCategories.firstOrNull { tab -> tab.id == categoryId }
        val order =
            if (categoryId == null || categoryId == UNCATEGORIZED_CATEGORY_ID) {
                LibraryPreferenceSnapshot.ALL_CATEGORY_ORDER
            } else {
                category?.order ?: return
            }

        val isFirst = category != null && selected.currentCategories.firstOrNull()?.id == category.id

        adapter.setLastUsedCategory(selected.selectedKind, order)
        adapter.setLastUsedCategoryAtTop(selected.selectedKind, isFirst)
    }

    private fun persistCollapsedSections(state: LibraryUiState) {
        if (state.grouping == LibraryGrouping.CATEGORY || state.grouping == LibraryGrouping.UNGROUPED) {
            adapter.setCollapsedCategories(state.collapsedCategoryIds)
        } else {
            adapter.setCollapsedDynamicGroups(state.collapsedDynamicGroups)
        }
    }

    private fun importBackup(uri: String) {
        viewModelScope.launch {
            val status =
                importer.import(uri).fold(
                    onSuccess = { report ->
                        LibraryImportStatus.Done(
                            works = report.restoredWorks,
                            chapters = report.restoredChapters,
                            skipped = report.ignored.size,
                        )
                    },
                    onFailure = { throwable ->
                        logFailure(type = LibraryLoadError.LIBRARY, throwable = throwable)
                        LibraryImportStatus.Failed(throwable.message ?: throwable.javaClass.simpleName)
                    },
                )

            events.send(LibraryEvent.ImportFinished(status))
            events.send(LibraryEvent.Resumed)
        }
    }

    private fun logFailure(
        type: LibraryLoadError,
        throwable: Throwable,
    ) {
        logger.log(Level.WARNING, "Library ${type.name.lowercase()} operation failed", throwable)
    }

    private data class PreferenceRead(
        val snapshot: LibraryPreferenceSnapshot,
        val mangaCategoryOrder: Int,
        val novelCategoryOrder: Int,
    )

    override fun onCleared() {
        bulk.close()
    }
}
