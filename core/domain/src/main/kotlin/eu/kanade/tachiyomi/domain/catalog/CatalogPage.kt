package eu.kanade.tachiyomi.domain.catalog

data class CatalogPage(
    val items: List<CatalogItem>,
    val hasMore: Boolean,
)
