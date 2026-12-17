package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** What the global search screen reports. */
sealed interface GlobalSearchEvent {
    /** What is searched, over which sources, and the search history. */
    sealed interface Search : GlobalSearchEvent

    /** A result and the library. */
    sealed interface Entries : GlobalSearchEvent

    data class SearchTextChanged(
        val text: String,
    ) : Search

    data object SearchSubmitted : Search

    data class RetryRequested(
        val sourceId: Long,
    ) : Search

    data object PinnedOnlyToggled : Search

    data object OnlyWithResultsToggled : Search

    data class ContentTypeSelected(
        val contentType: SourceContentType,
    ) : Search

    /** A source's row opened its own search; J2K records it as the last used source. */
    data class SourceOpened(
        val sourceId: Long,
    ) : Search

    data class HistoryEntryClicked(
        val entry: SearchHistoryEntry,
    ) : Search

    data class HistoryEntryRemoved(
        val entry: SearchHistoryEntry,
    ) : Search

    data object HistoryCleared : Search

    data class EntryClicked(
        val item: CatalogItem,
    ) : Entries

    data object EntryOpened : Entries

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

    data object NoticeShown : Entries
}
