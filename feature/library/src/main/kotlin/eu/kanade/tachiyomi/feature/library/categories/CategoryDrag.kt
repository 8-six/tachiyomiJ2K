package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.ui.components.LazyReorder

/** Where the pointer drags a category to, and the order that comes of it. */
@Immutable
internal data class CategoryDrag(
    val order: CategoryOrder,
    val reorder: LazyReorder,
)
