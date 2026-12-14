package eu.kanade.tachiyomi.domain.library

interface LibraryPreferences {
    val filter: LibraryFilter
    val sorting: LibrarySorting
    val grouping: LibraryGrouping
    val badgeSettings: LibraryBadgeSettings

    fun updateFilter(filter: LibraryFilter)

    fun updateSorting(sorting: LibrarySorting)

    fun updateGrouping(grouping: LibraryGrouping)

    fun updateBadgeSettings(settings: LibraryBadgeSettings)
}
