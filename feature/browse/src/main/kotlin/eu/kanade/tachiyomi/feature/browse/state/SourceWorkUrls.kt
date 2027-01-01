package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** The web addresses of a source's works. */
fun interface SourceWorkUrls {
    /** The web address of [item]; null when the source cannot give it. */
    suspend fun urlOf(item: CatalogItem): String?
}
