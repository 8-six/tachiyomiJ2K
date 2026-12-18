package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/** How one source answered a global search. */
sealed interface GlobalSearchOutcome {
    /** The first results of the source; empty when it found nothing. */
    data class Found(
        val items: List<CatalogItem>,
    ) : GlobalSearchOutcome

    data class Failed(
        val message: String,
        /** Set when the source's WebView can fix the failure, as a Cloudflare check or a login. */
        val webIssue: CatalogWebIssue? = null,
    ) : GlobalSearchOutcome

    /** A search with filters only, none of which this source has: J2K does not ask it, it would list everything. */
    data object Skipped : GlobalSearchOutcome
}
