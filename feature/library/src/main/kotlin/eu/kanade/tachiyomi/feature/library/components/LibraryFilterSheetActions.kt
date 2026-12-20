package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable

/**
 * What the filter sheet's buttons do besides filtering: update the library, fold every section, and
 * open the group-by or display options sheet in its place.
 */
@Immutable
internal data class LibraryFilterSheetActions(
    val onExpandAll: (Boolean) -> Unit = {},
    val onGroupByClick: () -> Unit = {},
    val onDisplayOptionsClick: () -> Unit = {},
    val onReorderFiltersClick: () -> Unit = {},
    val onUpdateClick: () -> Unit = {},
)
