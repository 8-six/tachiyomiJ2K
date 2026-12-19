package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable

/** The selection overflow's items J2K shows only for some picks: "Edit" and "Share". */
@Immutable
internal data class LibrarySelectionMenuItems(
    val isEditShown: Boolean = false,
    val isShareShown: Boolean = false,
)
