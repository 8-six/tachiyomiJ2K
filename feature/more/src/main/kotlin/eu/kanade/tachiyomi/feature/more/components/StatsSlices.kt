package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.more.state.StatsSlice

/** Stable holder for chart slices; the lists come from the immutable UI state. */
@Immutable
internal data class StatsSlices(
    val items: List<StatsSlice>,
)
