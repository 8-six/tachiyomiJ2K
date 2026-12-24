package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryEntry

/** One read of the library: the [entries] as stored and as [shown], and the categories of the same moment. */
data class LibraryEntriesRead(
    val entries: List<LibraryEntry>,
    val shown: List<LibraryEntry>,
    val mangaCategories: List<LibraryCategory>,
    val novelCategories: List<LibraryCategory>,
)
