package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad

/**
 * The first works of a source, as [SourceShelves] keeps them. [failure] is why the last load brought nothing; the
 * [items] of an earlier one stay beside it.
 */
data class SourceShelf(
    val items: List<CatalogItem>? = null,
    val isLoading: Boolean = false,
    val failure: CatalogLoad.Failed? = null,
    /** The source's site, which a failed shelf offers in the WebView; null when it has none. */
    val webUrl: String? = null,
    val askedAt: Long,
)
