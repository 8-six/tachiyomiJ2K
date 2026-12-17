package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** Entries whose covers a dialog stacks, such as the picks behind a read mark. */
@Immutable
data class LibraryCovers(
    val items: List<LibraryEntryItem> = emptyList(),
)
