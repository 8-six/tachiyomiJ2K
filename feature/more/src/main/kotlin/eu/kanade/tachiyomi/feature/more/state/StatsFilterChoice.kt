package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsKey

/** One value of a filter chip; [key] says what it filters. */
data class StatsFilterChoice(
    val key: StatsKey,
    val label: StatsLabel,
    val isSelected: Boolean,
)
