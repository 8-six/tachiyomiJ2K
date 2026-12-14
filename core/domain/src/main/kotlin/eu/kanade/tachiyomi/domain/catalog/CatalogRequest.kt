package eu.kanade.tachiyomi.domain.catalog

import eu.kanade.tachiyomi.core.domain.MediaKind

data class CatalogRequest(
    val sourceId: Long,
    val kind: MediaKind,
    val section: CatalogSection = CatalogSection.Popular,
    val filters: List<CatalogFilter> = emptyList(),
)
