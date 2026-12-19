package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryUiStateTest {
    private val entry =
        LibraryEntryItem(
            id = 1L,
            key = WorkKey(sourceId = 1L, path = "/a"),
            title = "A",
            kind = MediaKind.MANGA,
            readCount = 1,
            totalCount = 2,
        )

    private val loadedState =
        LibraryUiState(
            isLoading = false,
            sections = listOf(LibrarySection(key = LibraryGroupKey.All, entries = listOf(entry))),
        )

    @Test
    fun `a folded section with no visible entries still counts as entries`() {
        val folded =
            LibraryUiState(
                isLoading = false,
                sections = listOf(LibrarySection(key = LibraryGroupKey.Category(null), isCollapsed = true)),
            )

        assertTrue(folded.hasEntries)
        assertFalse(folded.isEmpty)
    }

    @Test
    fun `resuming keeps loading and entries unchanged`() {
        val loading = LibraryUiState()
        val loaded = loadedState

        val resumedLoading = loading.reduce(LibraryEvent.Resumed)
        val resumedLoaded = loaded.reduce(LibraryEvent.Resumed)

        assertEquals(loading, resumedLoading)
        assertEquals(loaded, resumedLoaded)
    }

    @Test
    fun `an import runs until it finishes and the result stays until dismissed`() {
        val done = LibraryImportStatus.Done(works = 1, chapters = 2, skipped = 0)
        val running = LibraryUiState().reduce(LibraryEvent.ImportPicked("content://x"))
        val finished = running.reduce(LibraryEvent.ImportFinished(done))

        assertEquals(LibraryImportStatus.Running, running.importStatus)
        assertEquals(done, finished.importStatus)
        assertEquals(LibraryImportStatus.Idle, finished.reduce(LibraryEvent.ImportStatusDismissed).importStatus)
    }

    @Test
    fun `kind and category selections are kept per media kind`() {
        val state =
            LibraryUiState()
                .reduce(LibraryEvent.CategorySelected(10L))
                .reduce(LibraryEvent.KindSelected(MediaKind.NOVEL))
                .reduce(LibraryEvent.CategorySelected(20L))

        assertEquals(MediaKind.NOVEL, state.selectedKind)
        assertEquals(10L, state.selectedMangaCategoryId)
        assertEquals(20L, state.selectedNovelCategoryId)
        assertEquals(20L, state.selectedCategoryId)

        val cleared = state.reduce(LibraryEvent.CategorySelected(null))

        assertNull(cleared.selectedNovelCategoryId)
        assertEquals(10L, cleared.selectedMangaCategoryId)
    }

    @Test
    fun `search tracks the query history and clear only resets the query`() {
        val searched =
            LibraryUiState()
                .reduce(LibraryEvent.SearchQueryChanged("blue"))
                .reduce(LibraryEvent.SearchSubmitted("blue"))
                .reduce(LibraryEvent.SearchQueryChanged("alpha"))
                .reduce(LibraryEvent.SearchSubmitted("alpha"))
                .reduce(LibraryEvent.SearchSubmitted("ALPHA"))

        assertEquals("ALPHA", searched.searchQuery)
        assertEquals(listOf("ALPHA", "blue"), searched.searchHistory)

        val cleared = searched.reduce(LibraryEvent.SearchCleared)

        assertEquals("", cleared.searchQuery)
        assertEquals(listOf("ALPHA", "blue"), cleared.searchHistory)
        assertFalse(cleared.isFilterActive)
    }

    @Test
    fun `blank search submissions do not change the query or history`() {
        val state =
            LibraryUiState(searchQuery = "blue")
                .reduce(LibraryEvent.SearchSubmitted("  "))

        assertEquals("blue", state.searchQuery)
        assertTrue(state.searchHistory.isEmpty())
    }

    @Test
    fun `filters sorting grouping badges and display settings update the state`() {
        val filter = LibraryFilter(unread = UnreadFilter.INCLUDE)
        val sorting = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false)
        val badges = LibraryBadgeSettings(isDownloadBadgeShown = true)
        val display =
            LibraryDisplaySettings(
                layout = LibraryLayout.LIST,
                gridSize = 1.5f,
                isStaggeredGrid = true,
                isCompactGridAuthors = true,
            )
        val state =
            LibraryUiState()
                .reduce(LibraryEvent.FilterChanged(filter))
                .reduce(LibraryEvent.SortingChanged(sorting))
                .reduce(LibraryEvent.GroupingChanged(LibraryGrouping.TAG))
                .reduce(LibraryEvent.BadgeSettingsChanged(badges))
                .reduce(LibraryEvent.DisplaySettingsChanged(display))

        assertEquals(filter, state.filter)
        assertNull(state.filter.mediaKind)
        assertEquals(sorting, state.sorting)
        assertEquals(LibraryGrouping.TAG, state.grouping)
        assertEquals(badges, state.badgeSettings)
        assertEquals(display, state.display)
        assertTrue(state.isFilterActive)

        val reset = state.reduce(LibraryEvent.FilterReset)

        assertEquals(LibraryFilter(), reset.filter)
        assertFalse(reset.isFilterActive)
    }

    @Test
    fun `individual display events update only their setting and clamp grid size`() {
        val state =
            LibraryUiState()
                .reduce(LibraryEvent.LayoutSelected(LibraryLayout.COVER_ONLY_GRID))
                .reduce(LibraryEvent.GridSizeChanged(9f))
                .reduce(LibraryEvent.UniformGridChanged(false))
                .reduce(LibraryEvent.OutlineOnCoversChanged(false))
                .reduce(LibraryEvent.CategoryItemCountChanged(true))
                .reduce(LibraryEvent.ShowEmptyCategoriesFilteringChanged(true))
                .reduce(LibraryEvent.SearchSuggestionsChanged(true))
                .reduce(LibraryEvent.CollapsedDynamicAtBottomChanged(true))

        assertEquals(LibraryLayout.COVER_ONLY_GRID, state.display.layout)
        assertEquals(2f, state.display.gridSize)
        assertFalse(state.display.isUniformGrid)
        assertFalse(state.display.isOutlineOnCovers)
        assertTrue(state.display.isCategoryItemCountShown)
        assertTrue(state.display.isShowingEmptyCategoriesWhileFiltering)
        assertTrue(state.display.isShowingSearchSuggestions)
        assertTrue(state.display.isCollapsedDynamicAtBottom)
    }

    @Test
    fun `category collapse updates category tabs and category sections`() {
        val tab = LibraryCategoryTab(id = 4L, name = "Reading", order = 1)
        val section =
            LibrarySection(
                key = LibraryGroupKey.Category(category = null),
                collapseKey = "4",
            )
        val state =
            LibraryUiState(
                mangaCategories = listOf(tab),
                sections = listOf(section),
            ).reduce(LibraryEvent.CategoryCollapsedToggled(4L))

        assertEquals(setOf(4L), state.collapsedCategoryIds)
        assertTrue(state.mangaCategories.single().isCollapsed)
        assertTrue(state.sections.single().isCollapsed)

        val expanded = state.reduce(LibraryEvent.CategoryCollapsedToggled(4L))

        assertTrue(expanded.collapsedCategoryIds.isEmpty())
        assertFalse(expanded.mangaCategories.single().isCollapsed)
        assertFalse(expanded.sections.single().isCollapsed)
    }

    @Test
    fun `dynamic group collapse updates matching sections only`() {
        val collapsedSection =
            LibrarySection(
                key = LibraryGroupKey.Tag("Action"),
                collapseKey = "1▄╪\t▄╪\t▄Action",
            )
        val otherSection =
            LibrarySection(
                key = LibraryGroupKey.Tag("Drama"),
                collapseKey = "1▄╪\t▄╪\t▄Drama",
            )
        val state =
            LibraryUiState(
                grouping = LibraryGrouping.TAG,
                sections = listOf(collapsedSection, otherSection),
            ).reduce(LibraryEvent.DynamicGroupCollapsedToggled("1▄╪\t▄╪\t▄Action"))

        assertEquals(setOf("1▄╪\t▄╪\t▄Action"), state.collapsedDynamicGroups)
        assertTrue(state.sections.first().isCollapsed)
        assertFalse(state.sections.last().isCollapsed)

        val expanded = state.reduce(LibraryEvent.DynamicGroupCollapsedToggled("1▄╪\t▄╪\t▄Action"))

        assertTrue(expanded.collapsedDynamicGroups.isEmpty())
        assertFalse(expanded.sections.first().isCollapsed)
    }

    @Test
    fun `collapse all updates category and dynamic groups according to grouping`() {
        val tab = LibraryCategoryTab(id = 4L, name = "Reading", order = 1)
        val categorySection =
            LibrarySection(
                key = LibraryGroupKey.Category(category = null),
                collapseKey = "4",
            )
        val categories =
            LibraryUiState(
                mangaCategories = listOf(tab),
                sections = listOf(categorySection),
            ).reduce(LibraryEvent.AllSectionsCollapsedChanged(true))
        val dynamicSection =
            LibrarySection(
                key = LibraryGroupKey.Source(sourceId = 1L, name = "Source"),
                collapseKey = "2▄╪\t▄╪\t▄1",
            )
        val dynamics =
            LibraryUiState(
                grouping = LibraryGrouping.SOURCE,
                sections = listOf(dynamicSection),
            ).reduce(LibraryEvent.AllSectionsCollapsedChanged(true))

        assertTrue(categories.mangaCategories.single().isCollapsed)
        assertTrue(categories.sections.single().isCollapsed)
        assertEquals(setOf("2▄╪\t▄╪\t▄1"), dynamics.collapsedDynamicGroups)
        assertTrue(dynamics.sections.single().isCollapsed)

        val expanded = dynamics.reduce(LibraryEvent.AllSectionsCollapsedChanged(false))

        assertTrue(expanded.collapsedDynamicGroups.isEmpty())
        assertFalse(expanded.sections.single().isCollapsed)
    }

    @Test
    fun `load failure clears loading and retry restores it`() {
        val failed =
            loadedState
                .reduce(LibraryEvent.LoadFailed(LibraryLoadError.LIBRARY))

        assertFalse(failed.isLoading)
        assertEquals(LibraryLoadError.LIBRARY, failed.error)
        assertFalse(failed.isEmpty)

        val retried = failed.reduce(LibraryEvent.RetryRequested)

        assertTrue(retried.isLoading)
        assertNull(retried.error)
    }

    @Test
    fun `preference changes do not clear loading or errors`() {
        val snapshot = LibraryPreferenceSnapshot(kind = MediaKind.MANGA)
        val loading = LibraryUiState()
        val loadingAfterPreference = loading.reduce(LibraryEvent.PreferencesLoaded(snapshot, null, null))

        assertTrue(loadingAfterPreference.isLoading)
        assertNull(loadingAfterPreference.error)

        val failed =
            LibraryUiState(isLoading = false, error = LibraryLoadError.LIBRARY)
                .reduce(LibraryEvent.PreferencesLoaded(snapshot, null, null))
                .reduce(LibraryEvent.FilterChanged(LibraryFilter(tags = listOf("Action"))))
                .reduce(LibraryEvent.SearchQueryChanged("blue"))
                .reduce(LibraryEvent.CategoryCollapsedToggled(4L))

        assertFalse(failed.isLoading)
        assertEquals(LibraryLoadError.LIBRARY, failed.error)

        val loaded =
            failed.reduce(
                LibraryEvent.DataLoaded(
                    content = LibraryContentData(),
                    snapshot = snapshot,
                    selectedMangaCategoryId = null,
                    selectedNovelCategoryId = null,
                ),
            )

        assertFalse(loaded.isLoading)
        assertNull(loaded.error)
        assertEquals("blue", loaded.searchQuery)
    }

    @Test
    fun `preference snapshot exposes last used category position`() {
        val snapshot =
            LibraryPreferenceSnapshot(
                kind = MediaKind.MANGA,
                isLastUsedCategoryAtTop = false,
            )

        val loaded = LibraryUiState().reduce(LibraryEvent.PreferencesLoaded(snapshot, null, null))

        assertFalse(loaded.isLastUsedCategoryAtTop)
    }

    @Test
    fun `cover ratio and colors reducers update remove and ignore invalid ratios`() {
        val colors = LibraryCoverColors(dominant = 10, text = 20)
        val set =
            LibraryUiState()
                .reduce(LibraryEvent.CoverRatioChanged(1L, 1.5f))
                .reduce(LibraryEvent.CoverColorsChanged(1L, colors))
                .reduce(LibraryEvent.CoverRatioChanged(2L, Float.NaN))
                .reduce(LibraryEvent.CoverRatioChanged(3L, 0f))

        assertEquals(mapOf(1L to 1.5f), set.coverRatios)
        assertEquals(mapOf(1L to colors), set.coverColors)

        val updated =
            set
                .reduce(LibraryEvent.CoverRatioChanged(1L, 2f))
                .reduce(LibraryEvent.CoverColorsChanged(1L, LibraryCoverColors(dominant = 30, text = 40)))

        assertEquals(mapOf(1L to 2f), updated.coverRatios)
        assertEquals(mapOf(1L to LibraryCoverColors(dominant = 30, text = 40)), updated.coverColors)

        val removed =
            updated
                .reduce(LibraryEvent.CoverRatioChanged(1L, null))
                .reduce(LibraryEvent.CoverColorsChanged(1L, null))

        assertTrue(removed.coverRatios.isEmpty())
        assertTrue(removed.coverColors.isEmpty())
    }

    @Test
    fun `search suggestions and history have explicit update and clear events`() {
        val withSuggestion =
            LibraryUiState()
                .reduce(LibraryEvent.SearchSuggestionChanged("Blue Period"))
                .reduce(LibraryEvent.SearchSubmitted("blue"))
                .reduce(LibraryEvent.SearchSubmitted("alpha"))

        assertEquals("Blue Period", withSuggestion.searchSuggestion)
        assertEquals(listOf("alpha", "blue"), withSuggestion.searchHistory)

        val clearedSuggestion = withSuggestion.reduce(LibraryEvent.SearchSuggestionChanged(" "))
        val clearedHistory = withSuggestion.reduce(LibraryEvent.SearchHistoryCleared)

        assertNull(clearedSuggestion.searchSuggestion)
        assertTrue(clearedHistory.searchHistory.isEmpty())
        assertEquals("alpha", clearedHistory.searchQuery)
    }

    @Test
    fun `search history keeps ten recent unique entries`() {
        val filled =
            (1..12).fold(LibraryUiState()) { current, index ->
                current.reduce(LibraryEvent.SearchSubmitted("query-$index"))
            }

        val state = filled.reduce(LibraryEvent.SearchSubmitted("QUERY-12"))

        assertEquals(10, state.searchHistory.size)
        assertEquals("QUERY-12", state.searchHistory.first())
        assertEquals("query-3", state.searchHistory.last())
    }

    @Test
    fun `empty and no results distinguish an empty library from an active query`() {
        val loaded = loadedState
        val filteredEmpty =
            LibraryUiState(isLoading = false, searchQuery = "missing")
        val empty = LibraryUiState(isLoading = false)

        assertFalse(loaded.isEmpty)
        assertTrue(empty.isEmpty)
        assertFalse(empty.hasNoResults)
        assertTrue(filteredEmpty.hasNoResults)
        assertFalse(filteredEmpty.isEmpty)
    }
}
