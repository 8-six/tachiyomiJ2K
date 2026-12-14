package eu.kanade.tachiyomi.domain.catalog

data class CatalogEntry(
    val item: CatalogItem,
    val isInLibrary: Boolean,
)
