@file:Suppress("TooManyFunctions") // Small pure reducers for disjoint event groups.

package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val importStatus: LibraryImportStatus = LibraryImportStatus.Idle,
    val selectedKind: MediaKind = MediaKind.MANGA,
    /** Set on J2K's filtered library: it takes the place of [filter], and nothing about the view is saved. */
    val scope: LibraryScope? = null,
    /** How many works of each kind the [scope] shows, for the switch between them. */
    val scopeCounts: Map<MediaKind, Int> = emptyMap(),
    val mangaCategories: List<LibraryCategoryTab> = emptyList(),
    val novelCategories: List<LibraryCategoryTab> = emptyList(),
    val selectedMangaCategoryId: Long? = null,
    val selectedNovelCategoryId: Long? = null,
    val isLastUsedCategoryAtTop: Boolean = true,
    val display: LibraryDisplaySettings = LibraryDisplaySettings(),
    val filter: LibraryFilter = LibraryFilter(),
    val filterOrder: List<LibraryFilterItem> = LibraryFilterItem.DEFAULT_ORDER,
    val isFilterTutorialShown: Boolean = false,
    val sorting: LibrarySorting = LibrarySorting(),
    /** The default category's own sort or dragged order, as J2K stores it. */
    val defaultCategoryOrder: String = "",
    val grouping: LibraryGrouping = LibraryGrouping.CATEGORY,
    val badgeSettings: LibraryBadgeSettings = LibraryBadgeSettings(),
    val collapsedCategoryIds: Set<Long> = emptySet(),
    val collapsedDynamicGroups: Set<String> = emptySet(),
    val coverRatios: Map<Long, Float> = emptyMap(),
    val coverColors: Map<Long, LibraryCoverColors> = emptyMap(),
    val searchQuery: String = "",
    val searchSuggestion: String? = null,
    val searchHistory: List<String> = emptyList(),
    /** The trackers with an account, for the tracker filter. */
    val trackers: List<LibraryTracker> = emptyList(),
    val sections: List<LibrarySection> = emptyList(),
    val filterOptions: LibraryFilterOptions = LibraryFilterOptions(),
    val error: LibraryLoadError? = null,
    val content: LibraryContentData? = null,
    /** Null while the list holds every category. */
    val categorySwitcher: LibraryCategorySwitcher? = null,
    val selectedKeys: Set<WorkKey> = emptySet(),
    val selectionAnchor: WorkKey? = null,
    val notice: LibraryNotice? = null,
    /** The library update that runs now; a header spins its refresh button while it covers the section. */
    val runningUpdate: LibraryUpdateRequest? = null,
    val bulkEdit: LibraryBulkEditForm? = null,
    val shareText: String? = null,
) {
    val isSelecting: Boolean
        get() = selectedKeys.isNotEmpty()

    val selectedCategoryId: Long?
        get() =
            when (selectedKind) {
                MediaKind.MANGA -> selectedMangaCategoryId
                MediaKind.NOVEL -> selectedNovelCategoryId
            }

    val currentCategories: List<LibraryCategoryTab>
        get() =
            when (selectedKind) {
                MediaKind.MANGA -> mangaCategories
                MediaKind.NOVEL -> novelCategories
            }

    val isFilterActive: Boolean
        get() = scope != null || filter.isActive || searchQuery.isNotBlank()

    /** A folded section and a category the selector can switch to still count: their entries are only hidden. */
    val hasEntries: Boolean
        get() =
            sections.any { section -> section.entries.isNotEmpty() || section.isCollapsed } ||
                categorySwitcher?.choices.orEmpty().any { choice -> choice.count > 0 }

    val isEmpty: Boolean
        get() = !isLoading && error == null && !hasEntries && !isFilterActive

    val hasNoResults: Boolean
        get() = !isLoading && error == null && !hasEntries && isFilterActive
}

fun LibraryUiState.reduce(event: LibraryEvent): LibraryUiState =
    if (event is LibraryEvent.BulkEvent) reduceBulk(event) else reduceOther(event).withLiveSelection()

private fun LibraryUiState.reduceOther(event: LibraryEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.UpdateRunChanged -> copy(runningUpdate = event.request)
        is LibraryEvent.BulkEvent, is LibraryEvent.NavigationEvent, is LibraryEvent.UpdateEvent -> this
        is LibraryEvent.ActionEvent -> reduceAction(event)
        is LibraryEvent.ImportEvent -> reduceImport(event)
        is LibraryEvent.LoadEvent -> reduceLoad(event)
        is LibraryEvent.PreferencesEvent -> reducePreferences(event)
        is LibraryEvent.SelectionEvent -> reduceSelection(event)
        is LibraryEvent.SearchEvent -> reduceSearch(event)
        is LibraryEvent.QueryEvent -> reduceQuery(event)
        is LibraryEvent.DisplayEvent -> reduceDisplay(event)
        is LibraryEvent.CollapseEvent -> reduceCollapse(event)
    }

// A finished action ends the selection, as in J2K, and its snackbar waits until shown.
private fun LibraryUiState.reduceAction(event: LibraryEvent.ActionEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.SelectionMarkedRead,
        is LibraryEvent.SelectionCategoriesSet,
        is LibraryEvent.CategoryCreated,
        is LibraryEvent.SelectionRemoved,
        LibraryEvent.SelectionDownloaded,
        -> this

        is LibraryEvent.EditEvent -> reduceEdit(event)

        is LibraryEvent.NoticePosted -> copy(notice = event.notice, selectedKeys = emptySet(), selectionAnchor = null)

        is LibraryEvent.NoticeUndone -> withoutNotice(event.notice)

        is LibraryEvent.NoticeDismissed -> withoutNotice(event.notice)
    }

// The bulk edit closes on Save or Cancel; a change after it closed is dropped.
private fun LibraryUiState.reduceEdit(event: LibraryEvent.EditEvent): LibraryUiState =
    when (event) {
        LibraryEvent.SelectionEditClicked, LibraryEvent.SelectionShared -> this
        is LibraryEvent.BulkEditOpened -> copy(bulkEdit = event.form)
        is LibraryEvent.BulkEditChanged -> if (bulkEdit == null) this else copy(bulkEdit = event.form)
        is LibraryEvent.SelectionEdited, LibraryEvent.BulkEditDismissed -> copy(bulkEdit = null)
        is LibraryEvent.ShareReady -> copy(shareText = event.text)
        LibraryEvent.ShareHandled -> copy(shareText = null)
    }

// A later notice may already have taken this one's place; that one stays.
private fun LibraryUiState.withoutNotice(shown: LibraryNotice): LibraryUiState =
    if (notice == shown) copy(notice = null) else this

private fun LibraryUiState.reduceImport(event: LibraryEvent.ImportEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.ImportPicked -> copy(importStatus = LibraryImportStatus.Running)
        is LibraryEvent.ImportStatusDismissed -> copy(importStatus = LibraryImportStatus.Idle)
        is LibraryEvent.ImportFinished -> copy(importStatus = event.status)
    }

private fun LibraryUiState.reduceLoad(event: LibraryEvent.LoadEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.LoadFailed -> {
            copy(isLoading = false, error = event.error)
        }

        LibraryEvent.RetryRequested -> {
            copy(isLoading = true, error = null)
        }

        LibraryEvent.Resumed,
        is LibraryEvent.StreamEntries,
        is LibraryEvent.EntriesRead,
        -> {
            this
        }

        is LibraryEvent.DataLoaded -> {
            applySnapshot(
                snapshot = event.snapshot,
                selectedMangaCategoryId = event.selectedMangaCategoryId,
                selectedNovelCategoryId = event.selectedNovelCategoryId,
            ).copy(
                isLoading = false,
                error = null,
                content = event.content,
            ).withDerived()
        }
    }

private fun LibraryUiState.reducePreferences(event: LibraryEvent.PreferencesEvent): LibraryUiState =
    when (event) {
        LibraryEvent.PreferencesChanged -> {
            this
        }

        LibraryEvent.FilterTutorialDismissed -> {
            copy(isFilterTutorialShown = true)
        }

        is LibraryEvent.PreferencesLoaded -> {
            applySnapshot(
                snapshot = event.snapshot,
                selectedMangaCategoryId = event.selectedMangaCategoryId,
                selectedNovelCategoryId = event.selectedNovelCategoryId,
            ).withDerived()
        }
    }

private fun LibraryUiState.applySnapshot(
    snapshot: LibraryPreferenceSnapshot,
    selectedMangaCategoryId: Long?,
    selectedNovelCategoryId: Long?,
): LibraryUiState =
    copy(
        display = snapshot.display,
        filter =
            filter.copy(
                mediaKind = null,
                unread = snapshot.filter.unread,
                downloaded = snapshot.filter.downloaded,
                completed = snapshot.filter.completed,
                tracked = snapshot.filter.tracked,
                bookmarked = snapshot.filter.bookmarked,
                seriesType = snapshot.filter.seriesType,
            ),
        filterOrder = snapshot.filterOrder,
        isFilterTutorialShown = snapshot.isFilterTutorialShown,
        sorting = snapshot.sorting,
        defaultCategoryOrder = snapshot.defaultCategoryOrder,
        grouping = if (scope != null && content != null) grouping else snapshot.grouping,
        badgeSettings = snapshot.badgeSettings,
        collapsedCategoryIds = if (scope == null) snapshot.collapsedCategoryIds else emptySet(),
        collapsedDynamicGroups = if (scope == null) snapshot.collapsedDynamicGroups else emptySet(),
        coverRatios = snapshot.coverRatios,
        coverColors = snapshot.coverColors,
        searchSuggestion = snapshot.searchSuggestion,
        selectedMangaCategoryId = selectedMangaCategoryId,
        selectedNovelCategoryId = selectedNovelCategoryId,
        isLastUsedCategoryAtTop = snapshot.isLastUsedCategoryAtTop,
    )

private fun LibraryUiState.reduceSelection(event: LibraryEvent.SelectionEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.ScopeOpened -> {
            if (scope == event.scope) {
                this
            } else {
                copy(
                    scope = event.scope,
                    searchQuery = event.query,
                    collapsedCategoryIds = emptySet(),
                    collapsedDynamicGroups = emptySet(),
                ).withDerived()
            }
        }

        is LibraryEvent.KindSelected -> {
            copy(selectedKind = event.kind).withDerived()
        }

        is LibraryEvent.CategorySelected -> {
            withCategory(event.categoryId).withDerived()
        }

        is LibraryEvent.CategoryReached -> {
            withCategory(event.categoryId)
        }
    }

private fun LibraryUiState.withCategory(categoryId: Long?): LibraryUiState =
    when (selectedKind) {
        MediaKind.MANGA -> copy(selectedMangaCategoryId = categoryId)
        MediaKind.NOVEL -> copy(selectedNovelCategoryId = categoryId)
    }

private fun LibraryUiState.reduceSearch(event: LibraryEvent.SearchEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.SearchQueryChanged -> {
            copy(searchQuery = event.query).withDerived()
        }

        is LibraryEvent.SearchSubmitted -> {
            submitSearch(event.query).withDerived()
        }

        LibraryEvent.SearchCleared -> {
            copy(searchQuery = "").withDerived()
        }

        is LibraryEvent.SearchSuggestionChanged -> {
            copy(searchSuggestion = event.suggestion?.takeIf { suggestion -> suggestion.isNotBlank() })
        }

        LibraryEvent.SearchHistoryCleared -> {
            copy(searchHistory = emptyList())
        }
    }

private fun LibraryUiState.submitSearch(query: String): LibraryUiState {
    val trimmed = query.trim()

    if (trimmed.isEmpty()) {
        return this
    }

    val history = listOf(trimmed) + searchHistory.filterNot { entry -> entry.equals(trimmed, ignoreCase = true) }

    return copy(searchQuery = trimmed, searchHistory = history.take(MAX_SEARCH_HISTORY))
}

private fun LibraryUiState.reduceQuery(event: LibraryEvent.QueryEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.FilterChanged -> {
            copy(filter = event.filter.copy(mediaKind = null)).withDerived()
        }

        LibraryEvent.FilterReset -> {
            copy(filter = LibraryFilter()).withDerived()
        }

        is LibraryEvent.FilterOrderChanged -> {
            copy(filterOrder = event.order)
        }

        is LibraryEvent.SortingChanged -> {
            copy(sorting = event.sorting).withDerived()
        }

        // The category changes in the database; the entries stream brings the new order.
        is LibraryEvent.CategorySortChanged,
        is LibraryEvent.CategoryRearranged,
        is LibraryEvent.EntryMovedToCategory,
        -> {
            this
        }

        is LibraryEvent.GroupingChanged -> {
            copy(grouping = event.grouping).withDerived()
        }

        is LibraryEvent.BadgeSettingsChanged -> {
            copy(badgeSettings = event.settings).withDerived()
        }
    }

private fun LibraryUiState.reduceDisplay(event: LibraryEvent.DisplayEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.DisplaySettingsChanged -> {
            copy(display = event.settings).withDerived()
        }

        is LibraryEvent.LayoutSelected -> {
            withDisplay { copy(layout = event.layout) }
        }

        is LibraryEvent.GridSizeChanged -> {
            withDisplay {
                copy(gridSize = event.size.coerceIn(minimumValue = MIN_GRID_SIZE, maximumValue = MAX_GRID_SIZE))
            }
        }

        is LibraryEvent.UniformGridChanged -> {
            withDisplay { copy(isUniformGrid = event.isEnabled) }
        }

        is LibraryEvent.StaggeredGridChanged -> {
            withDisplay { copy(isStaggeredGrid = event.isEnabled) }
        }

        is LibraryEvent.OutlineOnCoversChanged -> {
            withDisplay { copy(isOutlineOnCovers = event.isEnabled) }
        }

        is LibraryEvent.CompactGridAuthorsChanged -> {
            withDisplay { copy(isCompactGridAuthors = event.isEnabled) }
        }

        is LibraryEvent.CategoryItemCountChanged -> {
            withDisplay { copy(isCategoryItemCountShown = event.isEnabled) }
        }

        is LibraryEvent.ShowEmptyCategoriesFilteringChanged -> {
            withDisplay { copy(isShowingEmptyCategoriesWhileFiltering = event.isEnabled) }
        }

        is LibraryEvent.SearchSuggestionsChanged -> {
            withDisplay { copy(isShowingSearchSuggestions = event.isEnabled) }
        }

        is LibraryEvent.CollapsedDynamicAtBottomChanged -> {
            withDisplay { copy(isCollapsedDynamicAtBottom = event.isEnabled) }
        }

        is LibraryEvent.CoverRatioChanged -> {
            updateCoverRatio(event)
        }

        is LibraryEvent.CoverColorsChanged -> {
            updateCoverColors(event)
        }
    }

private fun LibraryUiState.updateCoverRatio(event: LibraryEvent.CoverRatioChanged): LibraryUiState {
    val ratio = event.ratio
    val ratios =
        when {
            ratio == null -> coverRatios - event.workId
            isValidCoverRatio(ratio) -> coverRatios + (event.workId to ratio)
            else -> coverRatios
        }

    return copy(coverRatios = ratios)
}

private fun LibraryUiState.updateCoverColors(event: LibraryEvent.CoverColorsChanged): LibraryUiState {
    val colors = event.colors
    val next = if (colors == null) coverColors - event.workId else coverColors + (event.workId to colors)

    return copy(coverColors = next)
}

private fun LibraryUiState.withDisplay(transform: LibraryDisplaySettings.() -> LibraryDisplaySettings): LibraryUiState =
    copy(display = display.transform()).withDerived()

private fun LibraryUiState.reduceCollapse(event: LibraryEvent.CollapseEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.CategoryCollapsedToggled -> toggleCategoryCollapsed(event.categoryId)
        is LibraryEvent.DynamicGroupCollapsedToggled -> toggleDynamicGroupCollapsed(event.collapseKey)
        is LibraryEvent.AllSectionsCollapsedChanged -> setAllSectionsCollapsed(event.isCollapsed)
    }

private const val MAX_SEARCH_HISTORY = 10
private const val MIN_GRID_SIZE = 0.5f
private const val MAX_GRID_SIZE = 2f

private fun LibraryUiState.withDerived(): LibraryUiState {
    val content = content ?: return this

    return buildLibraryUiState(this, content)
}

private fun LibraryUiState.toggleCategoryCollapsed(categoryId: Long): LibraryUiState {
    val isCollapsed = categoryId !in collapsedCategoryIds
    val ids = if (isCollapsed) collapsedCategoryIds + categoryId else collapsedCategoryIds - categoryId

    return copy(
        collapsedCategoryIds = ids,
        mangaCategories = mangaCategories.map { tab -> tab.copy(isCollapsed = tab.id in ids) },
        novelCategories = novelCategories.map { tab -> tab.copy(isCollapsed = tab.id in ids) },
        sections =
            sections.map { section ->
                val isCategorySection = section.key is LibraryGroupKey.Category

                if (isCategorySection && section.collapseKey == categoryId.toString()) {
                    section.copy(isCollapsed = isCollapsed)
                } else {
                    section
                }
            },
    ).withDerived()
}

private fun LibraryUiState.toggleDynamicGroupCollapsed(collapseKey: String): LibraryUiState {
    val isCollapsed = collapseKey !in collapsedDynamicGroups
    val keys = if (isCollapsed) collapsedDynamicGroups + collapseKey else collapsedDynamicGroups - collapseKey

    return copy(
        collapsedDynamicGroups = keys,
        sections =
            sections.map { section ->
                if (section.collapseKey == collapseKey) {
                    section.copy(isCollapsed = isCollapsed)
                } else {
                    section
                }
            },
    ).withDerived()
}

private fun LibraryUiState.setAllSectionsCollapsed(isCollapsed: Boolean): LibraryUiState =
    if (grouping == LibraryGrouping.CATEGORY || grouping == LibraryGrouping.UNGROUPED) {
        val ids =
            if (isCollapsed) {
                currentCategories.mapTo(mutableSetOf()) { tab -> tab.id } + UNCATEGORIZED_CATEGORY_ID
            } else {
                emptySet()
            }

        copy(
            collapsedCategoryIds = ids,
            mangaCategories = mangaCategories.map { tab -> tab.copy(isCollapsed = tab.id in ids) },
            novelCategories = novelCategories.map { tab -> tab.copy(isCollapsed = tab.id in ids) },
            sections =
                sections.map { section ->
                    if (section.key is LibraryGroupKey.Category) {
                        section.copy(isCollapsed = isCollapsed)
                    } else {
                        section
                    }
                },
        ).withDerived()
    } else {
        val keys =
            if (isCollapsed) {
                sections.mapNotNullTo(mutableSetOf()) { section -> section.collapseKey }
            } else {
                emptySet()
            }

        copy(
            collapsedDynamicGroups = keys,
            sections =
                sections.map { section ->
                    section.copy(isCollapsed = isCollapsed && section.collapseKey != null)
                },
        ).withDerived()
    }

internal const val UNCATEGORIZED_CATEGORY_ID = 0L
