package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/** How results show, from J2K's settings: `pref_display_catalogue_as_list` and the library's grid settings. */
@Immutable
data class SourceDisplay(
    val isList: Boolean = false,
    /** J2K's compact grid puts the title on the cover; the comfortable one puts it below. */
    val isCompactGrid: Boolean = false,
    val gridSize: Float = 1f,
    val isOutlined: Boolean = true,
    /** J2K's `browse_hide_in_library_items`. */
    val isInLibraryHidden: Boolean = false,
    /** J2K's `browse_show_duplicate_in_library_items`. */
    val isDuplicateBadgeShown: Boolean = false,
)
