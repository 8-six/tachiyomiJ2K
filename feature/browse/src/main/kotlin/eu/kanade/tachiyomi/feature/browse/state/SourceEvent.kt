package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** What the browse screen of one source sends its ViewModel. */
sealed interface SourceEvent {
    /** What runs and how the results show. */
    sealed interface Results : SourceEvent

    /** The filter sheet and the search history. */
    sealed interface Filters : SourceEvent

    /** A result and the library. */
    sealed interface Entries : SourceEvent

    /** The source's site in the WebView, and the return from it. */
    sealed interface WebView : SourceEvent

    /** J2K's Popular button: the source's own list, without search or filters. */
    data object PopularSelected : Results

    data object LatestSelected : Results

    data object SearchFocused : Results

    data object HistoryClosed : Results

    data class SearchTextChanged(
        val text: String,
    ) : Results

    data object SearchSubmitted : Results

    data object NextPageRequested : Results

    data object RetryRequested : Results

    /** The [layout] for this source alone, or the library's when it is null. */
    data class LayoutPicked(
        val layout: SourceLayout?,
    ) : Results

    /** The source's site opened in the WebView, from the top bar or from a failed page. */
    data object WebViewOpened : WebView

    /** The screen shows again; after the WebView it retries a failed page once, as J2K's reader does. */
    data object Resumed : WebView

    data object FilterSheetOpened : Filters

    /** J2K's row on top of the filters: closes the sheet and shows the search history, saved searches first. */
    data object SavedSearchesOpened : Filters

    data class FilterChanged(
        val path: SourceFilterPath,
        val filter: SourceFilter,
    ) : Filters

    data object FiltersReset : Filters

    /** The sheet closed: its filters run when they changed, as J2K's sheet does on dismiss. */
    data object FiltersApplied : Filters

    data class EntryClicked(
        val item: CatalogItem,
    ) : Entries

    data object EntryOpened : Entries

    /** J2K's long press: adds, or asks before removing a work already in the library. */
    data class EntryLongClicked(
        val item: CatalogItem,
    ) : Entries

    data object RemovalConfirmed : Entries

    data object RemovalDismissed : Entries

    data object RemovalUndone : Entries

    data class CategoriesPicked(
        val names: Set<String>,
    ) : Entries

    data object CategoryPickDismissed : Entries

    data class HistoryEntryClicked(
        val entry: SearchHistoryEntry,
    ) : Filters

    data class HistoryEntryRemoved(
        val entry: SearchHistoryEntry,
    ) : Filters

    data object HistoryCleared : Filters

    data object SaveSearchOpened : Filters

    data class SearchSaved(
        val name: String,
        val isOnAllSources: Boolean,
    ) : Filters

    data object SaveSearchDismissed : Filters

    data object NoticeShown : Entries
}
