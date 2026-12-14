package eu.kanade.tachiyomi.domain.library

data class LibrarySorting(
    val sort: LibrarySort = LibrarySort.TITLE,
    val isAscending: Boolean = true,
    val isTitleArticlesRemoved: Boolean = false,
)
