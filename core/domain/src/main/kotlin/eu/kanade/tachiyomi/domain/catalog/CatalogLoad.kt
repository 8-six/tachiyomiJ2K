package eu.kanade.tachiyomi.domain.catalog

sealed interface CatalogLoad {
    data object Idle : CatalogLoad

    data class Loading(
        val page: Int,
    ) : CatalogLoad

    data class Failed(
        val page: Int,
        val message: String,
        /** Set when the WebView can fix the failure; the screen then offers to open it. */
        val webIssue: CatalogWebIssue? = null,
    ) : CatalogLoad
}
