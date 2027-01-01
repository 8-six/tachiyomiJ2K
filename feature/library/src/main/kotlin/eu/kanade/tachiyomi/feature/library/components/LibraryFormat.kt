package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/** The ways to draw a category, in the order the library offers them. The compact grid can also hide its titles. */
internal enum class LibraryFormat(
    val label: Int,
    val icon: Int,
) {
    COMFORTABLE(R.string.library_format_comfortable, R.drawable.ic_covers_titled_24dp),
    COMPACT(R.string.library_format_compact, R.drawable.ic_covers_compact_24dp),
    ROW(R.string.library_format_row, R.drawable.ic_view_row_24dp),
    LIST(R.string.library_display_list, R.drawable.ic_view_list_24dp),
    ;

    /** The layout this format is stored as. The compact grid has no titles where [shared], the library's, has none. */
    fun layout(shared: LibraryLayout): LibraryLayout =
        when (this) {
            COMFORTABLE -> LibraryLayout.COMFORTABLE_GRID
            COMPACT -> shared.takeIf { it == LibraryLayout.COVER_ONLY_GRID } ?: LibraryLayout.COMPACT_GRID
            ROW -> LibraryLayout.ROW
            LIST -> LibraryLayout.LIST
        }
}

internal val LibraryLayout.format: LibraryFormat
    get() =
        when (this) {
            LibraryLayout.COMFORTABLE_GRID -> LibraryFormat.COMFORTABLE
            LibraryLayout.COMPACT_GRID, LibraryLayout.COVER_ONLY_GRID -> LibraryFormat.COMPACT
            LibraryLayout.ROW -> LibraryFormat.ROW
            LibraryLayout.LIST -> LibraryFormat.LIST
        }
