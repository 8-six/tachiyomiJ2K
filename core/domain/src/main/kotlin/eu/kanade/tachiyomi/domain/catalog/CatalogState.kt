package eu.kanade.tachiyomi.domain.catalog

import eu.kanade.tachiyomi.core.domain.WorkKey

data class CatalogState(
    val request: CatalogRequest,
    val entries: List<CatalogEntry> = emptyList(),
    val loadedPage: Int = 0,
    val hasMore: Boolean = true,
    val load: CatalogLoad = CatalogLoad.Idle,
    val libraryKeys: Set<WorkKey> = emptySet(),
) {
    val isEndOfList: Boolean get() = loadedPage > 0 && !hasMore

    val nextPage: Int get() = loadedPage + 1
}
