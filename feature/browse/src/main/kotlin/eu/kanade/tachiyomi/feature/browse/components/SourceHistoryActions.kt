package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry

/** What a tap in the search history does; a source and global search run an entry their own way. */
@Immutable
internal data class SourceHistoryActions(
    val onClick: (SearchHistoryEntry) -> Unit,
    val onRemove: (SearchHistoryEntry) -> Unit,
    val onClear: () -> Unit,
)
