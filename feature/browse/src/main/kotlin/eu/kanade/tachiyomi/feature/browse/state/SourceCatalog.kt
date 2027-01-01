package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/**
 * One source as the browse screen reads it: an extension source, an LNReader plugin or Local. Implementations run the
 * source off the main thread; [page] throws what the source throws, so the screen can show its message.
 */
interface SourceCatalog {
    val name: String

    val kind: MediaKind

    val hasLatest: Boolean

    val isLocal: Boolean

    val isConfigurable: Boolean

    /** The source's site, which J2K's Open in WebView shows; null for Local and sources without one. */
    val webUrl: String?
        get() = null

    /** Null while the source's works have no address, as those of Local. */
    val workUrls: SourceWorkUrls?
        get() = null

    /** Why the site did not answer, read from [error] thrown by [page]; null when only its own message tells. */
    fun webIssue(error: Throwable): CatalogWebIssue? = null

    /** The source's filters with their default values; empty when it has none or they could not be read. */
    suspend fun defaultFilters(): List<SourceFilter>

    /** One page of [section]; a search sends [filters] as the source's own filters. */
    suspend fun page(
        section: CatalogSection,
        page: Int,
        filters: List<SourceFilter>,
    ): CatalogPage
}
