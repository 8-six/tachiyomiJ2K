package eu.kanade.tachiyomi.domain.library

data class LibraryQuery(
    val filter: LibraryFilter = LibraryFilter(),
    val search: LibrarySearch = LibrarySearch(),
    val sorting: LibrarySorting = LibrarySorting(),
    val grouping: LibraryGrouping = LibraryGrouping.UNGROUPED,
    val defaultOrder: LibraryDefaultOrder = LibraryDefaultOrder(),
)
