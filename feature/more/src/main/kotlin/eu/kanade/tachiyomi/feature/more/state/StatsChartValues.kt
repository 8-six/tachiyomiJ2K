package eu.kanade.tachiyomi.feature.more.state

import androidx.compose.runtime.Immutable

/** Stable holder for the header chart values; the list comes from the immutable UI state. */
@Immutable
data class StatsChartValues(
    val items: List<StatsChartValue>,
)
