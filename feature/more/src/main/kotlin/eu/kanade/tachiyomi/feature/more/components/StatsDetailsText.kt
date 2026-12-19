package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsFilterKind

@StringRes
internal fun statName(stat: StatsStat): Int =
    when (stat) {
        StatsStat.SERIES_TYPE -> R.string.stats_stat_series_type
        StatsStat.STATUS -> R.string.stats_stat_status
        StatsStat.READ_DURATION -> R.string.stats_read_duration
        StatsStat.SCORE -> R.string.stats_stat_score
        StatsStat.LENGTH -> R.string.stats_stat_length
        StatsStat.LANGUAGE -> R.string.stats_stat_language
        StatsStat.SOURCE -> R.string.stats_stat_source
        StatsStat.TRACKER -> R.string.stats_stat_tracker
        StatsStat.CATEGORY -> R.string.stats_stat_category
        StatsStat.TAG -> R.string.stats_stat_tag
        StatsStat.START_YEAR -> R.string.stats_stat_start_year
    }

@StringRes
internal fun sortName(sort: StatsSort): Int =
    when (sort) {
        StatsSort.COUNT_DESC -> R.string.stats_sort_count
        StatsSort.PROGRESS_DESC -> R.string.stats_sort_progress
        StatsSort.MEAN_SCORE_DESC -> R.string.stats_sort_score
    }

/** A filter chip is named as the stat it filters. */
@StringRes
internal fun filterName(kind: StatsFilterKind): Int = statName(kind.stat)

/** A mean score with one decimal, in the reader's number format. */
@Composable
@ReadOnlyComposable
internal fun scoreText(score: Double): String = String.format(LocalConfiguration.current.locales[0], "%.1f", score)
