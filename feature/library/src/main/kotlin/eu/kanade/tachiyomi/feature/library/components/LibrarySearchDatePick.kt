package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.domain.library.LibrarySearchComparator
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchOption

/** A day to pick for [option]; a null [comparator] picks the two ends of a range. */
internal data class LibrarySearchDatePick(
    val option: LibrarySearchOption,
    val comparator: LibrarySearchComparator?,
)
