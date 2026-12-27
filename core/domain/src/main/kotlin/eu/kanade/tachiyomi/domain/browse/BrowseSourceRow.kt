package eu.kanade.tachiyomi.domain.browse

data class BrowseSourceRow(
    val source: BrowseSource,
    val isPinned: Boolean = false,
    val isLastUsed: Boolean = false,
)
