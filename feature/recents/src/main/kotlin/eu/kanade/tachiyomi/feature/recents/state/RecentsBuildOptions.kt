package eu.kanade.tachiyomi.feature.recents.state

/** How the list of Recents is cut and ordered. */
internal data class RecentsBuildOptions(
    val search: String = "",
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    val shown: Set<RecentsShown> = RecentsShown.entries.toSet(),
    val isReadShown: Boolean = false,
    val isSortedByFetch: Boolean = false,
)
