package eu.kanade.tachiyomi.domain.catalog

sealed interface CatalogSection {
    data object Popular : CatalogSection

    data object Latest : CatalogSection

    data class Search(
        val query: String,
    ) : CatalogSection
}
