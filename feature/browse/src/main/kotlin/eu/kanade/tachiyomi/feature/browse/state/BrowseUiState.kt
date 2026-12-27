package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.browse.SourceContentType

@Immutable
data class BrowseUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** The pinned sources, each shown with its covers. */
    val pinned: List<BrowseSourceRow> = emptyList(),
    /** The sources without covers: those not pinned, or every match of a search. */
    val others: List<BrowseSourceGroup> = emptyList(),
    /** The covers of the pinned sources, by source; one that was not asked yet has none. */
    val shelves: Map<Long, BrowseShelf> = emptyMap(),
    /** The user pulled the list and the covers are loading again. */
    val isRefreshing: Boolean = false,
    val isShowingContentTypeFilter: Boolean = false,
    val contentType: SourceContentType = SourceContentType.ALL,
    val query: String = "",
    /** Kept for this screen only: J2K had no repository grouping to store. */
    val isGroupedByRepository: Boolean = false,
    val icons: Map<Long, String> = emptyMap(),
    /** J2K's `browse_source_category`: the category that limits the list. */
    val category: SourceCategoryState = SourceCategoryState(),
    val works: WorkState = WorkState(),
) {
    val isSearching: Boolean
        get() = query.isNotBlank()

    val isEmpty: Boolean
        get() = pinned.isEmpty() && others.isEmpty()
}

/** The events that only change what this screen holds; the others write preferences. */
fun BrowseUiState.reduce(event: BrowseEvent): BrowseUiState =
    when (event) {
        is BrowseEvent.QueryChanged -> {
            copy(query = event.query)
        }

        BrowseEvent.GroupingToggled -> {
            copy(isGroupedByRepository = !isGroupedByRepository)
        }

        BrowseEvent.Retried -> {
            copy(isLoading = true, hasError = false)
        }

        is BrowseEvent.ContentTypeSelected,
        is BrowseEvent.PinToggled,
        is BrowseEvent.SourceHidden,
        is BrowseEvent.SourceUnhidden,
        is BrowseEvent.SourceOpened,
        is BrowseEvent.Category,
        is BrowseEvent.Shelf,
        is BrowseEvent.Works,
        -> {
            this
        }
    }
