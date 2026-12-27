package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.library.LibraryTitles

/** J2K's GlobalSearchController: one row per source, its filter buttons and the search history. */
@Immutable
data class GlobalSearchUiState(
    val request: GlobalSearchRequest = GlobalSearchRequest(),
    val searchText: String = "",
    /** Set while the search field is empty: J2K shows the search history then. */
    val isHistoryOpen: Boolean = false,
    /** The sources are still being read; no row is known yet. */
    val isLoadingSources: Boolean = true,
    val rows: List<GlobalSearchRow> = emptyList(),
    /** Icon URLs by source. */
    val icons: Map<Long, String> = emptyMap(),
    /** J2K's `only_search_pinned`. */
    val isPinnedOnly: Boolean = false,
    /** J2K's `only_search_with_results`. */
    val isOnlyWithResults: Boolean = false,
    val contentType: SourceContentType = SourceContentType.ALL,
    val isShowingContentTypeFilter: Boolean = false,
    /** J2K's `global_search_source_category`: the category that limits the sources asked. */
    val category: SourceCategoryState = SourceCategoryState(),
    /** The extension the search is limited to, by the name of its source; null when it is not. */
    val extensionName: String? = null,
    val history: SourceSearchLists = SourceSearchLists(),
    val categoryPick: SourceCategoryPick? = null,
    /** The library work whose removal waits for a confirmation. */
    val removal: CatalogItem? = null,
    val notice: SourceNotice? = null,
    /** Counts the removals, so each one gets a message of its own with its own time to undo. */
    val removals: Int = 0,
    /** A work stored and ready to open; the screen navigates once and reports [GlobalSearchEvent.EntryOpened]. */
    val openedEntry: WorkKey? = null,
    /** J2K's `browse_hide_in_library_items`. */
    val isInLibraryHidden: Boolean = false,
    /** J2K's `browse_show_duplicate_in_library_items`. */
    val isDuplicateBadgeShown: Boolean = false,
    val libraryTitles: LibraryTitles = LibraryTitles.EMPTY,
) {
    val query: String
        get() = request.query

    /**
     * The rows shown: with `only_search_with_results`, only those with covers. With `browse_hide_in_library_items`,
     * library works leave the rows, and a row left with none says it has no results.
     */
    val shownRows: List<GlobalSearchRow>
        get() {
            val visible = if (isInLibraryHidden) rows.map { row -> row.withoutLibraryWorks() } else rows

            return if (isOnlyWithResults) visible.filter { row -> row.hasResults } else visible
        }

    val pendingCount: Int
        get() = rows.count { row -> row.status == GlobalSearchRowStatus.Loading }

    val isSearching: Boolean
        get() = pendingCount > 0

    val isHistoryShown: Boolean
        get() = isHistoryOpen && !history.isEmpty

    /** Every source answered and none had results, while only rows with results show. */
    val isEmptyOfResults: Boolean
        get() = isOnlyWithResults && rows.isNotEmpty() && !isSearching && shownRows.isEmpty()

    /** J2K's duplicate badge: the covers outside the library whose title is in it from another source. */
    val duplicateKeys: Set<WorkKey>
        get() =
            if (isDuplicateBadgeShown) {
                rows
                    .asSequence()
                    .mapNotNull { row -> row.status as? GlobalSearchRowStatus.Results }
                    .flatMap { results -> results.entries }
                    .filter { entry -> libraryTitles.isDuplicate(item = entry.item, isInLibrary = entry.isInLibrary) }
                    .mapTo(mutableSetOf()) { entry -> entry.item.key }
            } else {
                emptySet()
            }
}

private fun GlobalSearchRow.withoutLibraryWorks(): GlobalSearchRow {
    val results = status as? GlobalSearchRowStatus.Results ?: return this
    val entries = results.entries.filterNot { entry -> entry.isInLibrary }

    return copy(status = if (entries.isEmpty()) GlobalSearchRowStatus.Empty else results.copy(entries = entries))
}
