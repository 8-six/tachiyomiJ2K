package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsReleaseHistory
import eu.kanade.tachiyomi.domain.release.ReleasePredictor
import java.time.LocalDate
import java.time.ZoneId

internal object UpcomingDaysBuilder {
    fun forecasts(
        histories: List<RecentsReleaseHistory>,
        today: LocalDate,
        zone: ZoneId,
    ): List<UpcomingForecast> {
        val until = lastUpcomingMonth(today).atEndOfMonth()

        return histories.mapNotNull { entry ->
            ReleasePredictor
                .predict(history = entry.history, today = today, until = until, zone = zone)
                ?.let { forecast -> UpcomingForecast(work = entry.work, forecast = forecast) }
        }
    }

    /** One entry per day with a release, soonest first; the regular works of a day come before the rough ones. */
    fun days(
        forecasts: List<UpcomingForecast>,
        kindFilter: RecentsKindFilter,
        query: String,
    ): List<UpcomingDay> {
        val trimmed = query.trim()
        val shown =
            forecasts.filter { (work, _) ->
                kindFilter.accepts(work.kind) && work.title.contains(trimmed, ignoreCase = true)
            }

        val dated =
            shown.flatMap { (work, forecast) ->
                forecast.releases.map { release ->
                    release.date to
                        UpcomingRelease(
                            key = "${work.id}|${release.date}",
                            work = work,
                            chapterNumber = release.chapterNumber,
                            intervalDays = forecast.intervalDays,
                            confidence = forecast.confidence,
                        )
                }
            }

        val byDate = dated.groupBy({ (date, _) -> date }, { (_, release) -> release })

        return byDate.toSortedMap().map { (date, releases) ->
            UpcomingDay(
                date = date,
                releases =
                    releases.sortedWith(
                        compareBy<UpcomingRelease> { release -> release.confidence }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { release -> release.work.title },
                    ),
            )
        }
    }
}
