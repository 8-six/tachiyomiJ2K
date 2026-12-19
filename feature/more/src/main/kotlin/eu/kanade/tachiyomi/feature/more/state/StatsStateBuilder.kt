package eu.kanade.tachiyomi.feature.more.state

import java.time.LocalDate

/** Number of days in the reading chart, today included, as J2K's week view. */
const val STATS_DAYS = 7

internal fun StatsData.toUiState(
    environment: StatsEnvironment,
    today: LocalDate,
): StatsUiState {
    val readByDay = days.associateBy { reading -> reading.day }

    return StatsUiState(
        isLoading = false,
        overview = overview,
        downloadedChapters = downloadedChapters,
        statuses = statuses.map { count -> StatsSlice(StatsLabel.Status(count.value), count.works) },
        kinds = kinds.map { count -> StatsSlice(StatsLabel.Kind(count.value), count.works) },
        sources =
            sources.map { count ->
                val name = environment.sourceName(count.value) ?: count.value.toString()

                StatsSlice(StatsLabel.Named(name), count.works)
            },
        trackers =
            trackers.map { tracker ->
                val name = environment.trackerName(tracker.syncId) ?: tracker.syncId.toString()

                StatsSlice(label = StatsLabel.Named(name), works = tracker.works, meanScore = tracker.meanScore)
            },
        days =
            (STATS_DAYS - 1 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                val reading = readByDay[day]

                StatsDay(day = day, chapters = reading?.chapters ?: 0, readDuration = reading?.readDuration ?: 0L)
            },
    )
}
