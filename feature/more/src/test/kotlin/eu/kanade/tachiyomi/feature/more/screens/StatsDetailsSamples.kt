package eu.kanade.tachiyomi.feature.more.screens

import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsFilterChoice
import eu.kanade.tachiyomi.feature.more.state.StatsFilterGroup
import eu.kanade.tachiyomi.feature.more.state.StatsFilterKind
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import eu.kanade.tachiyomi.feature.more.state.StatsPeriod
import java.time.LocalDate

/** States the detailed statistics tests and screenshots share. */
internal object StatsDetailsSamples {
    val statuses =
        StatsFilterGroup(
            kind = StatsFilterKind.STATUS,
            choices =
                listOf(
                    StatsFilterChoice(StatsKey.Status(1), StatsLabel.Status(1), isSelected = false),
                    StatsFilterChoice(StatsKey.Status(2), StatsLabel.Status(2), isSelected = true),
                ),
        )

    val languages =
        StatsFilterGroup(
            kind = StatsFilterKind.LANGUAGE,
            choices =
                listOf(
                    StatsFilterChoice(StatsKey.Language("en"), StatsLabel.Language("en"), isSelected = false),
                    StatsFilterChoice(StatsKey.Language("ko"), StatsLabel.Language("ko"), isSelected = false),
                ),
        )

    val byType =
        StatsDetailsUiState(
            isLoading = false,
            filters = listOf(statuses, languages),
            rows =
                listOf(
                    StatsDetailsRow(
                        label = StatsLabel.Series(SeriesType.MANGA),
                        count = 24,
                        meanScore = 7.84,
                        chaptersRead = 812,
                        totalChapters = 1430,
                        readDuration = 86_400_000L,
                    ),
                    StatsDetailsRow(
                        label = StatsLabel.Series(SeriesType.WEBTOON),
                        count = 9,
                        chaptersRead = 240,
                        totalChapters = 600,
                        readDuration = 7_200_000L,
                    ),
                    StatsDetailsRow(
                        label = StatsLabel.Resource(R.string.stats_not_rated),
                        count = 1,
                        totalChapters = 1,
                    ),
                ),
        )

    val week =
        StatsDetailsUiState(
            isLoading = false,
            stat = StatsStat.READ_DURATION,
            period =
                StatsPeriod(
                    start = LocalDate.of(2026, 12, 12),
                    end = LocalDate.of(2026, 12, 18),
                    readDuration = 9_000_000L,
                ),
            rows =
                listOf(
                    StatsDetailsRow(
                        label = StatsLabel.Named("Solo Leveling"),
                        count = 12,
                        chaptersRead = 12,
                        readDuration = 6_000_000L,
                        sublabel = "Webtoons",
                        workKey = WorkKey(sourceId = 5L, path = "/solo"),
                    ),
                    StatsDetailsRow(
                        label = StatsLabel.Named("Frieren"),
                        count = 3,
                        chaptersRead = 3,
                        readDuration = 3_000_000L,
                        sublabel = "MangaDex",
                        workKey = WorkKey(sourceId = 6L, path = "/frieren"),
                    ),
                ),
        )
}
