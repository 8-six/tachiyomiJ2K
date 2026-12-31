package eu.kanade.tachiyomi.feature.library.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/** The ways to draw a category that the library offers; where a grid puts the titles is a choice of its own. */
internal enum class LibraryFormat(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    /** What picking it draws. */
    val layout: LibraryLayout,
) {
    GRID(R.string.library_format_grid, R.drawable.ic_grid_view_24dp, LibraryLayout.COMFORTABLE_GRID),
    ROW(R.string.library_format_row, R.drawable.ic_view_row_24dp, LibraryLayout.ROW),
    LIST(R.string.library_display_list, R.drawable.ic_view_list_24dp, LibraryLayout.LIST),
}

internal val LibraryLayout.format: LibraryFormat
    get() =
        when (this) {
            LibraryLayout.ROW -> LibraryFormat.ROW

            LibraryLayout.LIST -> LibraryFormat.LIST

            LibraryLayout.COMPACT_GRID, LibraryLayout.COMFORTABLE_GRID, LibraryLayout.COVER_ONLY_GRID,
            -> LibraryFormat.GRID
        }
