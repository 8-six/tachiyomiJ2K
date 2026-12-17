package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseSource

/** A source a global search asks: how Browse lists it, and the catalogue that answers. */
data class GlobalSearchTarget(
    val source: BrowseSource,
    val catalog: SourceCatalog,
    val isPinned: Boolean = false,
)
