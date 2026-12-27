package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad

/** The covers of a pinned source, with those of the library marked. */
@Immutable
data class BrowseShelf(
    val entries: List<CatalogEntry> = emptyList(),
    /** J2K's duplicate badge: the covers outside the library whose title is in it from another source. */
    val duplicateKeys: Set<WorkKey> = emptySet(),
    /** No answer came yet; false while covers already shown load again. */
    val isAwaited: Boolean = false,
    /** Why there are no covers; null when an earlier load left some to show. */
    val failure: CatalogLoad.Failed? = null,
    val webUrl: String? = null,
)
