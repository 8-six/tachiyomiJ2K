package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate

@Immutable
data class HistoryUiState(
    val today: LocalDate,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val items: List<HistoryItem> = emptyList(),
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** Without a novel there is no type to choose. */
    val hasNovels: Boolean = false,
    val query: String = "",
    val isOutlineOnCovers: Boolean = true,
    val isCollapsedByDefault: Boolean = true,
    /** Rows the user opened or closed against [isCollapsedByDefault]. */
    val toggledKeys: Set<String> = emptySet(),
    val hasMore: Boolean = false,
    /** How many rows were read, which grows with each [HistoryEvent.LoadMore]. */
    val readLimit: Int = 0,
) {
    /** The rows under the day each was last read, the newest first. */
    val days: Map<LocalDate, List<HistoryItem>> = items.groupBy { item -> item.date }
}

fun HistoryUiState.isExpanded(item: HistoryItem): Boolean {
    val isToggled = item.key in toggledKeys
    val isOpenByDefault = !isCollapsedByDefault

    return item.readChapters.size > 1 && isToggled != isOpenByDefault
}
