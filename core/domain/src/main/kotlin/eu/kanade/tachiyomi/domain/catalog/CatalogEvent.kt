package eu.kanade.tachiyomi.domain.catalog

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface CatalogEvent {
    data class RequestChanged(
        val request: CatalogRequest,
    ) : CatalogEvent

    data object RefreshRequested : CatalogEvent

    data object NextPageRequested : CatalogEvent

    data object RetryRequested : CatalogEvent

    data class PageLoaded(
        val page: Int,
        val result: CatalogPage,
    ) : CatalogEvent

    data class PageFailed(
        val page: Int,
        val message: String,
        val webIssue: CatalogWebIssue? = null,
    ) : CatalogEvent

    data class LibraryChanged(
        val keys: Set<WorkKey>,
    ) : CatalogEvent
}
