package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.feature.library.components.LibraryFormat

/** Where the picks of a category's menu go. */
@Immutable
internal data class CategoryMenuActions(
    val onFormatPick: (LibraryFormat) -> Unit = {},
    val onFlagsChange: (CategoryFlags) -> Unit = {},
    val onDetailsChange: (CategoryDetails) -> Unit = {},
    val onRename: () -> Unit = {},
    val onHide: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
