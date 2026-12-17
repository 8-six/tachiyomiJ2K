package eu.kanade.tachiyomi.feature.recents.state

/** How the Recents list is cut: the tab, the search, the type chip and "Show read in All". */
internal data class RecentsBuildOptions(
    val isGrouped: Boolean,
    val search: String,
    val kindFilter: RecentsKindFilter,
    val isReadShown: Boolean,
)
