package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsSort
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

internal fun List<StatsDetailsRow>.chartValues(
    stat: StatsStat,
    sort: StatsSort = StatsSort.COUNT_DESC,
): StatsChartValues =
    when (stat) {
        StatsStat.SCORE -> {
            val counts =
                mapNotNull { row ->
                    (row.label as? StatsLabel.Named)?.name?.toIntOrNull()?.let { score -> score to row.count }
                }.toMap()
            val items =
                (1..SCORE_BARS).map { score ->
                    StatsChartValue(label = StatsLabel.Named(score.toString()), value = (counts[score] ?: 0).toLong())
                }

            StatsChartValues(items = items)
        }

        StatsStat.START_YEAR -> {
            val years = mapNotNull { row -> yearCount(row) }.sortedBy { entry -> entry.first }
            val items =
                years.map { (year, count) ->
                    StatsChartValue(label = StatsLabel.Named(year.toString()), value = count.toLong())
                }

            StatsChartValues(items = items)
        }

        StatsStat.READ_DURATION -> {
            val items =
                map { row -> StatsChartValue(label = row.label, value = row.readDuration) }
                    .filter { value -> value.value > 0L }

            StatsChartValues(items = items)
        }

        StatsStat.LENGTH, StatsStat.SOURCE, StatsStat.TAG -> {
            val items =
                map { row -> StatsChartValue(label = row.label, value = row.count.toLong()) }
                    .filter { value -> value.value > 0L }

            StatsChartValues(items = items)
        }

        StatsStat.SERIES_TYPE,
        StatsStat.STATUS,
        StatsStat.LANGUAGE,
        StatsStat.TRACKER,
        StatsStat.CATEGORY,
        -> {
            if (sort == StatsSort.MEAN_SCORE_DESC) {
                StatsChartValues(items = emptyList())
            } else {
                val items =
                    map { row ->
                        val value =
                            if (sort == StatsSort.PROGRESS_DESC) row.chaptersRead.toLong() else row.count.toLong()

                        StatsChartValue(label = row.label, value = value)
                    }.filter { value -> value.value > 0L }

                StatsChartValues(items = items)
            }
        }
    }

private const val SCORE_BARS = 10

private fun yearCount(row: StatsDetailsRow): Pair<Int, Int>? =
    (row.label as? StatsLabel.Named)?.name?.toIntOrNull()?.let { year -> year to row.count }
