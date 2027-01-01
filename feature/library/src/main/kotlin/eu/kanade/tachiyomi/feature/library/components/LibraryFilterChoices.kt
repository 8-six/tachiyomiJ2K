package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

/** What the filter menu offers for the library as it is now. */
@Immutable
internal data class LibraryFilterChoices(
    val filter: LibraryFilter = LibraryFilter(),
    val seriesTypes: List<SeriesType> = emptyList(),
    val trackers: List<LibraryTracker> = emptyList(),
) {
    // A menu with one series type would not narrow anything. One that is on stays, so it can be turned off.
    val shownTypes: List<SeriesType>
        get() = seriesTypes.takeIf { types -> types.size > 1 } ?: listOfNotNull(filter.seriesType)

    val isTrackingShown: Boolean
        get() = trackers.isNotEmpty() || filter.tracked != FilterState.IGNORE
}

internal fun LibraryUiState.filterChoices(): LibraryFilterChoices =
    LibraryFilterChoices(filter = filter, seriesTypes = filterOptions.seriesTypes, trackers = trackers)
