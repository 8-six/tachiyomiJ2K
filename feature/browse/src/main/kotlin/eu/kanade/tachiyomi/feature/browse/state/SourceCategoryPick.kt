package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** J2K's category dialog when adding asks: the categories of the work's kind, in their order. */
@Immutable
data class SourceCategoryPick(
    val item: CatalogItem,
    val names: List<String>,
)
