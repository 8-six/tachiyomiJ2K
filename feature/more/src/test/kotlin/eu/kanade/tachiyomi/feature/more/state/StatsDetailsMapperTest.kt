package eu.kanade.tachiyomi.feature.more.state

import eu.kanade.tachiyomi.core.data.stats.StatsCategory
import eu.kanade.tachiyomi.core.data.stats.StatsFilter
import eu.kanade.tachiyomi.core.data.stats.StatsGroup
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsOptions
import eu.kanade.tachiyomi.core.data.stats.StatsPeriodWork
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StatsDetailsMapperTest {
    private val environment =
        FakeStatsEnvironment(
            now = 0L,
            sources = mapOf(5L to "Bato"),
            trackers = mapOf(2 to "AniList"),
        )

    @Test
    fun `every key names its value or the fixed fallback`() {
        assertEquals(StatsLabel.Series(SeriesType.MANGA), StatsKey.Series(SeriesType.MANGA).toLabel(environment))
        assertEquals(StatsLabel.Status(1), StatsKey.Status(1).toLabel(environment))
        assertEquals(StatsLabel.Named("0"), StatsKey.Length(first = 0, last = 0).toLabel(environment))
        assertEquals(StatsLabel.Named("1–10"), StatsKey.Length(first = 1, last = 10).toLabel(environment))
        assertEquals(StatsLabel.Named("201+"), StatsKey.Length(first = 201, last = null).toLabel(environment))
        assertEquals(StatsLabel.Named("Bato"), StatsKey.Source(5L).toLabel(environment))
        assertEquals(StatsLabel.Named("9"), StatsKey.Source(9L).toLabel(environment))
        assertEquals(StatsLabel.Named("Drama"), StatsKey.Tag("Drama").toLabel(environment))
        assertEquals(StatsLabel.Named("7"), StatsKey.Score(7).toLabel(environment))
        assertEquals(StatsLabel.Resource(R.string.stats_not_rated), StatsKey.Score(null).toLabel(environment))
        assertEquals(StatsLabel.Language("en"), StatsKey.Language("en").toLabel(environment))
        assertEquals(
            StatsLabel.Resource(R.string.stats_status_unknown),
            StatsKey.Language(null).toLabel(environment),
        )
        assertEquals(StatsLabel.Named("AniList"), StatsKey.Tracker(2).toLabel(environment))
        assertEquals(StatsLabel.Resource(R.string.stats_not_tracked), StatsKey.Tracker(null).toLabel(environment))
        assertEquals(StatsLabel.Named("Reading"), StatsKey.Category(4L, "Reading").toLabel(environment))
        assertEquals(
            StatsLabel.Resource(R.string.stats_default_category),
            StatsKey.Category(StatsCategory.DEFAULT_ID, null).toLabel(environment),
        )
        assertEquals(StatsLabel.Named("2024"), StatsKey.StartYear(2024).toLabel(environment))
        assertEquals(StatsLabel.Resource(R.string.stats_not_started), StatsKey.StartYear(null).toLabel(environment))
    }

    @Test
    fun `filter chips hide single values unless they are already picked`() {
        val options =
            StatsOptions(
                seriesTypes = listOf(SeriesType.MANGA, SeriesType.WEBTOON),
                sources = listOf(5L),
                statuses = listOf(1, 2),
                languages = listOf("en", "ko"),
                categories = listOf(StatsCategory(4L, "Reading")),
            )

        val groups = options.toFilterGroups(filter = StatsFilter(statuses = setOf(2)), environment = environment)

        assertEquals(
            listOf(StatsFilterKind.SERIES_TYPE, StatsFilterKind.STATUS, StatsFilterKind.LANGUAGE),
            groups.map { group -> group.kind },
        )
        assertEquals(
            listOf(
                StatsFilterChoice(StatsKey.Status(1), StatsLabel.Status(1), isSelected = false),
                StatsFilterChoice(StatsKey.Status(2), StatsLabel.Status(2), isSelected = true),
            ),
            groups.single { group -> group.kind == StatsFilterKind.STATUS }.choices,
        )
    }

    @Test
    fun `a group keeps its counts, score and time in the row`() {
        val group =
            StatsGroup(
                key = StatsKey.Source(5L),
                count = 3,
                meanScore = 8.25,
                chaptersRead = 12,
                totalChapters = 30,
                readDuration = 60_000L,
            )

        assertEquals(
            StatsDetailsRow(
                label = StatsLabel.Named("Bato"),
                count = 3,
                meanScore = 8.25,
                chaptersRead = 12,
                totalChapters = 30,
                readDuration = 60_000L,
            ),
            group.toRow(environment),
        )
    }

    @Test
    fun `a period work becomes a title row measured by its time read`() {
        val work =
            StatsPeriodWork(
                id = 2L,
                title = "Tower",
                sourceId = 5L,
                readDuration = 90_000L,
                chapters = 4,
            )

        assertEquals(
            StatsDetailsRow(
                label = StatsLabel.Named("Tower"),
                count = 4,
                chaptersRead = 4,
                readDuration = 90_000L,
            ),
            work.toRow(),
        )
    }

    @Test
    fun `the score and length lists drop the empty groups`() {
        val rows =
            listOf(
                StatsDetailsRow(label = StatsLabel.Named("1"), count = 0),
                StatsDetailsRow(label = StatsLabel.Named("2"), count = 3),
            )

        assertEquals(listOf(3), rows.filterEmpty(StatsStat.SCORE).map { it.count })
        assertEquals(listOf(3), rows.filterEmpty(StatsStat.LENGTH).map { it.count })
        assertEquals(listOf(0, 3), rows.filterEmpty(StatsStat.STATUS).map { it.count })
    }
}
