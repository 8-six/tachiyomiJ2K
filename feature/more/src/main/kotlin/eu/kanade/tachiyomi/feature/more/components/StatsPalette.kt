package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.ui.graphics.Color
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.StatsChartColors
import eu.kanade.tachiyomi.feature.more.state.StatsLabel

/** J2K's pie palette, from the shared design system tokens. */
internal fun statsPalette(): List<Color> = StatsChartColors.pie

/** The color J2K gives one slice or card label of [stat] at [index]. */
internal fun statsSliceColor(
    stat: StatsStat,
    label: StatsLabel,
    index: Int,
): Color =
    when (stat) {
        StatsStat.SERIES_TYPE, StatsStat.LANGUAGE, StatsStat.TRACKER, StatsStat.CATEGORY -> {
            StatsChartColors.pie[index % StatsChartColors.pie.size]
        }

        StatsStat.STATUS -> {
            (label as? StatsLabel.Status)?.let { status ->
                StatsChartColors.status(status.code)
            } ?: StatsChartColors.status(0)
        }

        StatsStat.SCORE -> {
            (label as? StatsLabel.Named)?.name?.toIntOrNull()?.let(StatsChartColors::score)
                ?: StatsChartColors.pie[SOURCE_COLOR_INDEX]
        }

        StatsStat.LENGTH -> {
            StatsChartColors.scores[index.coerceIn(minimumValue = 0, maximumValue = StatsChartColors.scores.lastIndex)]
        }

        StatsStat.SOURCE, StatsStat.TAG, StatsStat.READ_DURATION -> {
            StatsChartColors.pie[SOURCE_COLOR_INDEX]
        }

        StatsStat.START_YEAR -> {
            if (label is StatsLabel.Resource) StatsChartColors.pie[0] else StatsChartColors.pie[SOURCE_COLOR_INDEX]
        }
    }

private const val SOURCE_COLOR_INDEX = 1
