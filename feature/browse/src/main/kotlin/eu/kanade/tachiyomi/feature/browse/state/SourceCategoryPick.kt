package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.ui.components.CategoryPick
import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** J2K's category dialog over [items]: the categories of their kinds, in their order. */
@Immutable
data class SourceCategoryPick(
    val items: List<CatalogItem>,
    val picks: List<CategoryPick>,
    /** The works come into the library whatever is picked, as when adding asks for the categories. */
    val isAdding: Boolean = true,
)
