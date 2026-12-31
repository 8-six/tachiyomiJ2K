package eu.kanade.tachiyomi.feature.library.components

import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout

/** The ways to draw a category, in the order the library offers them. */
internal val LibraryFormats =
    listOf(
        LibraryLayout.COMFORTABLE_GRID,
        LibraryLayout.COMPACT_GRID,
        LibraryLayout.COVER_ONLY_GRID,
        LibraryLayout.ROW,
        LibraryLayout.LIST,
    )

internal val LibraryLayout.label: Int
    get() =
        when (this) {
            LibraryLayout.COMFORTABLE_GRID -> R.string.library_format_normal
            LibraryLayout.COMPACT_GRID -> R.string.library_format_compact
            LibraryLayout.COVER_ONLY_GRID -> R.string.library_covers
            LibraryLayout.ROW -> R.string.library_format_row
            LibraryLayout.LIST -> R.string.library_display_list
        }

internal val LibraryLayout.icon: Int
    get() =
        when (this) {
            LibraryLayout.COMFORTABLE_GRID -> R.drawable.ic_covers_titled_24dp
            LibraryLayout.COMPACT_GRID -> R.drawable.ic_covers_compact_24dp
            LibraryLayout.COVER_ONLY_GRID -> R.drawable.ic_covers_24dp
            LibraryLayout.ROW -> R.drawable.ic_view_row_24dp
            LibraryLayout.LIST -> R.drawable.ic_view_list_24dp
        }
