package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.SeriesType

/** What the search builder offers for the library as it is now. */
@Immutable
data class LibrarySearchBuilderState(
    val seriesTypes: List<SeriesType> = emptyList(),
    /** The day picker starts at the first work added. */
    val earliestDateAdded: Long? = null,
    /** Only a tracker gives works a score. */
    val hasScore: Boolean = false,
    /** "Optional" needs a term to be the alternative of. */
    val hasQuery: Boolean = false,
) {
    /** A menu with one series type would not narrow anything, as in J2K. */
    val options: List<LibrarySearchOption>
        get() =
            LibrarySearchOption.entries.filter { option ->
                when (option) {
                    LibrarySearchOption.SERIES_TYPE -> seriesTypes.size > 1

                    LibrarySearchOption.SCORE -> hasScore

                    LibrarySearchOption.TITLE,
                    LibrarySearchOption.AUTHOR,
                    LibrarySearchOption.ARTIST,
                    LibrarySearchOption.DESCRIPTION,
                    LibrarySearchOption.TAG,
                    LibrarySearchOption.SOURCE,
                    LibrarySearchOption.LANGUAGE,
                    LibrarySearchOption.BOOKMARK_COLOR,
                    LibrarySearchOption.DATE_ADDED,
                    LibrarySearchOption.UNREAD,
                    LibrarySearchOption.READ,
                    LibrarySearchOption.TOTAL,
                    -> true
                }
            }
}

internal fun LibraryUiState.searchBuilderState(): LibrarySearchBuilderState =
    LibrarySearchBuilderState(
        seriesTypes = filterOptions.searchTypes,
        earliestDateAdded = filterOptions.earliestDateAdded,
        hasScore = trackers.isNotEmpty(),
        hasQuery = searchQuery.isNotBlank(),
    )
