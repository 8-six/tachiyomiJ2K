package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.more.state.StatsDay

/** Stable holder for the week chart days; the list comes from the immutable UI state. */
@Immutable
internal data class StatsDays(
    val items: List<StatsDay>,
)
