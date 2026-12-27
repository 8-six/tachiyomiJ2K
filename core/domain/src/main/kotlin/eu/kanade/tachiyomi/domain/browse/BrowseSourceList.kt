package eu.kanade.tachiyomi.domain.browse

/** The Browse tab: the [pinned] sources, each once, and the [others] in groups. */
data class BrowseSourceList(
    val pinned: List<BrowseSourceRow> = emptyList(),
    val others: List<BrowseSourceGroup> = emptyList(),
    val isShowingContentTypeFilter: Boolean = false,
)
