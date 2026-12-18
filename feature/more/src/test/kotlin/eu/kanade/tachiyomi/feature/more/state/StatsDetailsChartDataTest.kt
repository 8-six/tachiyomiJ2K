package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsStat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatsDetailsChartDataTest {
    @Test
    fun `each stat picks its j2k chart style`() {
        assertEquals(StatsChartStyle.PIE, StatsStat.SERIES_TYPE.chartStyle())
        assertEquals(StatsChartStyle.PIE, StatsStat.STATUS.chartStyle())
        assertEquals(StatsChartStyle.PIE, StatsStat.LANGUAGE.chartStyle())
        assertEquals(StatsChartStyle.PIE, StatsStat.TRACKER.chartStyle())
        assertEquals(StatsChartStyle.PIE, StatsStat.CATEGORY.chartStyle())
        assertEquals(StatsChartStyle.BAR, StatsStat.SCORE.chartStyle())
        assertEquals(StatsChartStyle.BAR, StatsStat.LENGTH.chartStyle())
        assertEquals(StatsChartStyle.BAR, StatsStat.READ_DURATION.chartStyle())
        assertEquals(StatsChartStyle.BAR, StatsStat.SOURCE.chartStyle())
        assertEquals(StatsChartStyle.BAR, StatsStat.TAG.chartStyle())
        assertEquals(StatsChartStyle.LINE, StatsStat.START_YEAR.chartStyle())
    }

    @Test
    fun `chart values count works and time read, dropping empty groups`() {
        val rows =
            listOf(
                StatsDetailsRow(label = StatsLabel.Named("A"), count = 3, readDuration = 60_000L),
                StatsDetailsRow(label = StatsLabel.Named("B"), count = 0, readDuration = 0L),
            )

        assertEquals(listOf(3L), rows.chartValues(StatsStat.STATUS).items.map { it.value })
        assertEquals(listOf(60_000L), rows.chartValues(StatsStat.READ_DURATION).items.map { it.value })
    }
}
