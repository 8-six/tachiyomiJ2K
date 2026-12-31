package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** The categories that the library's panel edits, and where the changes go. */
@Immutable
data class CategoriesEditor(
    val state: CategoriesUiState = CategoriesUiState(),
    val onEvent: (CategoriesEvent) -> Unit = {},
    /** The category whose menu the panel opens with, until [onEdited] says that it did. */
    val editedId: Long? = null,
    val onEdited: () -> Unit = {},
)
