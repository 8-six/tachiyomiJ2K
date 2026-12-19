package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable

/** What the search history shows on one source: its saved searches, then its recent searches. */
@Immutable
data class SourceSearchLists(
    val saved: List<SearchHistoryEntry> = emptyList(),
    val recent: List<SearchHistoryEntry> = emptyList(),
) {
    val isEmpty: Boolean
        get() = saved.isEmpty() && recent.isEmpty()
}
