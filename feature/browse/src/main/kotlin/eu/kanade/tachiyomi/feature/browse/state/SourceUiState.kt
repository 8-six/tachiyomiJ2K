package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.domain.library.LibraryTitles

/** The browse screen of one source, as J2K's BrowseSourceController shows it. */
@Immutable
data class SourceUiState(
    val title: String = "",
    val isOpening: Boolean = true,
    /** The source is not installed any more. */
    val isUnavailable: Boolean = false,
    val hasLatest: Boolean = false,
    val isConfigurable: Boolean = false,
    val isLocal: Boolean = false,
    /** The source's site for J2K's Open in WebView; null when it has none. */
    val webUrl: String? = null,
    val catalog: CatalogState? = null,
    /** J2K's Latest button; a search or a filter runs over it until both are cleared. */
    val isLatest: Boolean = false,
    val query: String = "",
    val defaultFilters: List<SourceFilter> = emptyList(),
    val appliedFilters: List<SourceFilter> = emptyList(),
    /** The filters the open sheet edits; null while it is closed. */
    val draftFilters: List<SourceFilter>? = null,
    /** The saved and recent searches take the page while the search field is in use and empty. */
    val isHistoryOpen: Boolean = false,
    val searchText: String = "",
    /** Counts the times something else than typing set [searchText], so the field takes each one. */
    val searchTextSets: Int = 0,
    val display: SourceDisplay = SourceDisplay(),
    val history: SourceSearchLists = SourceSearchLists(),
    /** The search the save dialog names; null while it is closed. */
    val saveDraft: SearchHistoryEntry? = null,
    val categoryPick: SourceCategoryPick? = null,
    /** The library works whose removal waits for a confirmation. */
    val removal: List<CatalogItem> = emptyList(),
    val selection: SourceSelection = SourceSelection(),
    /** The source can give the web address of a work, to share it. */
    val hasWorkUrls: Boolean = false,
    /** The addresses for the system's share sheet; null while there is nothing to send. */
    val shareText: String? = null,
    val notice: SourceNotice? = null,
    /** Counts the removals, so each one gets a message of its own with its own time to undo. */
    val removals: Int = 0,
    /** A work stored and ready to open; the screen navigates once and reports [SourceEvent.EntryOpened]. */
    val openedEntry: WorkKey? = null,
    val libraryTitles: LibraryTitles = LibraryTitles.EMPTY,
) {
    val hasActiveFilters: Boolean
        get() = appliedFilters != defaultFilters

    /** A query or a changed filter runs a search, as J2K's pager does. */
    val isFiltered: Boolean
        get() = query.isNotBlank() || hasActiveFilters

    val section: CatalogSection
        get() =
            when {
                isFiltered -> CatalogSection.Search(query)
                isLatest -> CatalogSection.Latest
                else -> CatalogSection.Popular
            }

    val hasFilters: Boolean
        get() = defaultFilters.isNotEmpty()

    /** The results shown: J2K's `browse_hide_in_library_items` leaves library works out. */
    val entries: List<CatalogEntry>
        get() = catalog?.entries.orEmpty().filter { entry -> !display.isInLibraryHidden || !entry.isInLibrary }

    val load: CatalogLoad
        get() = catalog?.load ?: CatalogLoad.Idle

    val isEndOfList: Boolean
        get() = catalog?.isEndOfList == true

    val isHistoryShown: Boolean
        get() = isHistoryOpen && searchText.isBlank() && !history.isEmpty

    /** J2K's duplicate badge: the results outside the library whose title is in it from another source. */
    val duplicateKeys: Set<WorkKey>
        get() =
            if (display.isDuplicateBadgeShown) {
                entries
                    .filter { entry -> libraryTitles.isDuplicate(item = entry.item, isInLibrary = entry.isInLibrary) }
                    .mapTo(mutableSetOf()) { entry -> entry.item.key }
            } else {
                emptySet()
            }
}
