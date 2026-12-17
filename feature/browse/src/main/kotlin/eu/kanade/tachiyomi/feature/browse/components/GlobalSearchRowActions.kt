package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRow

/** What a source's row of global search does: open the source's search, retry it, open or toggle a work. */
@Immutable
internal data class GlobalSearchRowActions(
    val onOpenSource: (GlobalSearchRow) -> Unit,
    val onRetry: (sourceId: Long) -> Unit,
    val onClick: (CatalogItem) -> Unit,
    val onLongClick: (CatalogItem) -> Unit,
)
