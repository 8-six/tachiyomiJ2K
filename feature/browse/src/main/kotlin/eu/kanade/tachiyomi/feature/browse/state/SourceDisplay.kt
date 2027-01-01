package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/** How results show: as the library shows its works, or in the layout picked for the source alone. */
@Immutable
data class SourceDisplay(
    val layout: SourceLayout = SourceLayout.COMFORTABLE,
    /** The layout picked for this source; null while it follows the library. */
    val ownLayout: SourceLayout? = null,
    val gridSize: Float = 1f,
    val isOutlined: Boolean = true,
    /** J2K's `compact_grid_authors`: the author under the title on a cover. */
    val isCompactAuthorShown: Boolean = false,
    /** J2K's `browse_hide_in_library_items`. */
    val isInLibraryHidden: Boolean = false,
    /** J2K's `browse_show_duplicate_in_library_items`. */
    val isDuplicateBadgeShown: Boolean = false,
) {
    val isList: Boolean
        get() = layout == SourceLayout.LIST
}
