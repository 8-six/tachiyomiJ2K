package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.release.PredictedRelease
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.domain.release.ReleaseForecast
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class UpcomingDaysBuilderTest {
    private val christmas = LocalDate.parse("2026-12-25")
    private val january = LocalDate.parse("2027-01-08")
    private val forecasts =
        listOf(
            forecast(id = 1L, title = "blue", confidence = ReleaseConfidence.ROUGH, christmas),
            forecast(id = 2L, title = "Frieren", ReleaseConfidence.REGULAR, january, christmas),
            forecast(id = 3L, title = "Aria", ReleaseConfidence.REGULAR, christmas, kind = MediaKind.NOVEL),
        )

    @Test
    fun `each day lists the regular works by title before the rough ones, the soonest day first`() {
        assertEquals(
            listOf(christmas to listOf("Aria", "Frieren", "blue"), january to listOf("Frieren")),
            days(),
        )
    }

    @Test
    fun `the type and the search narrow the works`() {
        assertEquals(listOf(christmas to listOf("Aria")), days(kindFilter = RecentsKindFilter.NOVEL))
        assertEquals(listOf(christmas to listOf("blue")), days(query = " BLUE "))
    }

    @Test
    fun `the page ends with the second month after the current one`() {
        assertEquals(LocalDate.parse("2027-02-28"), lastUpcomingDay(LocalDate.parse("2026-12-31")))
    }

    private fun days(
        kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
        query: String = "",
    ): List<Pair<LocalDate, List<String>>> =
        UpcomingDaysBuilder.days(forecasts = forecasts, kindFilter = kindFilter, query = query).map { day ->
            day.date to day.releases.map { release -> release.work.title }
        }

    private fun forecast(
        id: Long,
        title: String,
        confidence: ReleaseConfidence,
        vararg dates: LocalDate,
        kind: MediaKind = MediaKind.MANGA,
    ): UpcomingForecast =
        UpcomingForecast(
            work = recentsWork(id = id, title = title, kind = kind),
            forecast =
                ReleaseForecast(
                    intervalDays = 7,
                    confidence = confidence,
                    releases = dates.map { date -> PredictedRelease(date = date, chapterNumber = null) },
                ),
        )
}
