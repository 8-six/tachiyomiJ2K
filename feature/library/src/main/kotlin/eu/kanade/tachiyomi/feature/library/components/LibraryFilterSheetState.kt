package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.NO_FILTER_CHOICE

/**
 * What the J2K filter sheet shows: the filter groups, and whether every section is expanded so its
 * expand or collapse button reads right. [areAllExpanded] is null when there is one section, as J2K
 * hides the button then.
 */
@Immutable
internal data class LibraryFilterSheetState(
    val filter: LibraryFilter,
    val areAllExpanded: Boolean?,
    val trackers: List<LibraryTracker> = emptyList(),
    val seriesTypes: List<SeriesType> = listOf(SeriesType.MANGA),
    val filterOrder: List<LibraryFilterItem> = LibraryFilterItem.DEFAULT_ORDER,
)

/**
 * The groups on offer, in the saved order. As J2K does, Tracked needs a logged-in tracker and the series type needs a
 * library with more than manga; a group that is filtering stays, so it can be turned off.
 */
internal val LibraryFilterSheetState.shownItems: List<LibraryFilterItem>
    get() =
        filterOrder.filter { item ->
            when (item) {
                LibraryFilterItem.TRACKED -> {
                    trackers.isNotEmpty() || isFiltering(item)
                }

                LibraryFilterItem.SERIES_TYPE -> {
                    seriesTypes.size > 1 || isFiltering(item)
                }

                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.BOOKMARKED,
                -> {
                    true
                }
            }
        }

internal fun LibraryFilterSheetState.isFiltering(item: LibraryFilterItem): Boolean {
    val group = item.group

    return if (group == null) filter.seriesType != null else group.choiceIn(filter) != NO_FILTER_CHOICE
}

// J2K hides the expand and collapse button when there is a single section to fold.
internal fun LibraryUiState.filterSheetState(): LibraryFilterSheetState =
    LibraryFilterSheetState(
        filter = filter,
        areAllExpanded = sections.takeIf { it.size > 1 }?.none { section -> section.isCollapsed },
        trackers = trackers,
        seriesTypes = filterOptions.seriesTypes,
        filterOrder = filterOrder,
    )
