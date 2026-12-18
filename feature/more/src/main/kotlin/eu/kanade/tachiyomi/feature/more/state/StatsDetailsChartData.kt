package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsStat

/** The header chart J2K draws for each stat: a pie for shares, bars for ranges and a line for years. */
internal fun StatsStat.chartStyle(): StatsChartStyle =
    when (this) {
        StatsStat.SERIES_TYPE,
        StatsStat.STATUS,
        StatsStat.LANGUAGE,
        StatsStat.TRACKER,
        StatsStat.CATEGORY,
        -> StatsChartStyle.PIE

        StatsStat.START_YEAR -> StatsChartStyle.LINE

        StatsStat.SCORE,
        StatsStat.LENGTH,
        StatsStat.READ_DURATION,
        StatsStat.SOURCE,
        StatsStat.TAG,
        -> StatsChartStyle.BAR
    }

internal fun List<StatsDetailsRow>.chartValues(stat: StatsStat): StatsChartValues {
    val items =
        map { row ->
            StatsChartValue(
                label = row.label,
                value = if (stat == StatsStat.READ_DURATION) row.readDuration else row.count.toLong(),
            )
        }.filter { value -> value.value > 0L }

    return StatsChartValues(items = items)
}
