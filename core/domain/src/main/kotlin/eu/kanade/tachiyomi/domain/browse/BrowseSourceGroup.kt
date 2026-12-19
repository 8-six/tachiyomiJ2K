package eu.kanade.tachiyomi.domain.browse

data class BrowseSourceGroup(
    val section: BrowseSection,
    val rows: List<BrowseSourceRow>,
)
