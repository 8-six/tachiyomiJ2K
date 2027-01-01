package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** What the buttons over the selected categories do. */
@Immutable
internal data class CategorySelectionActions(
    val onClose: () -> Unit = {},
    val onUpdate: () -> Unit = {},
    val onMarkRead: () -> Unit = {},
    val onHide: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
