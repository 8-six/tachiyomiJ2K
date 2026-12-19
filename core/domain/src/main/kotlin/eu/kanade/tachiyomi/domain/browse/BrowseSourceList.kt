package eu.kanade.tachiyomi.domain.browse

data class BrowseSourceList(
    val groups: List<BrowseSourceGroup>,
    val isShowingContentTypeFilter: Boolean,
)
