package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** How one source answered a global search. */
sealed interface GlobalSearchOutcome {
    /** The first results of the source; empty when it found nothing. */
    data class Found(
        val items: List<CatalogItem>,
    ) : GlobalSearchOutcome

    data class Failed(
        val message: String,
    ) : GlobalSearchOutcome

    /** A search with filters only, none of which this source has: J2K does not ask it, it would list everything. */
    data object Skipped : GlobalSearchOutcome
}
