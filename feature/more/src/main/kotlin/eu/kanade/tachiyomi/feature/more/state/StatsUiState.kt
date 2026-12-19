package eu.kanade.tachiyomi.feature.more.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.LibraryOverview

@Immutable
data class StatsUiState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val overview: LibraryOverview = LibraryOverview(),
    val statuses: List<StatsSlice> = emptyList(),
    val kinds: List<StatsSlice> = emptyList(),
    val sources: List<StatsSlice> = emptyList(),
    val trackers: List<StatsSlice> = emptyList(),
    val days: List<StatsDay> = emptyList(),
    val downloadedChapters: Long = 0L,
) {
    val isEmpty: Boolean
        get() = !isLoading && !isLoadFailed && overview.works == 0L
}
