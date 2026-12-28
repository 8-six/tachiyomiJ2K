package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.domain.release.ReleasePredictor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** The releases predicted from the day after [today] to [until], again when the chapters of the library change. */
internal fun RecentsRepository.forecastsStream(
    today: RecentsToday,
    until: LocalDate,
): Flow<List<UpcomingForecast>> {
    val since = today.date.minusDays(ReleasePredictor.HISTORY_DAYS).atStartOfDay(today.zone)
    val histories =
        releaseHistoriesStream(
            statuses = ReleasePredictor.activeStatuses,
            since = since.toInstant().toEpochMilli(),
        )

    return histories
        .map { entries -> UpcomingDaysBuilder.forecasts(histories = entries, today = today, until = until) }
        .distinctUntilChanged()
}
