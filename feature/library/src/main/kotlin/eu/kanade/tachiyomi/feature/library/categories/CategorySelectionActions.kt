package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** What the menu of the selected categories does. */
@Immutable
internal data class CategorySelectionActions(
    val onClose: () -> Unit = {},
    val onUpdate: () -> Unit = {},
    val onMarkRead: () -> Unit = {},
    val onHide: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
