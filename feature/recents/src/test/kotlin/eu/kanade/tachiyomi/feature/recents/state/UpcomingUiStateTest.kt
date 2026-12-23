package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.release.PredictedRelease
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.domain.release.ReleaseForecast
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class UpcomingUiStateTest {
    private val today = LocalDate.parse("2026-12-22")
    private val christmas = LocalDate.parse("2026-12-25")
    private val january = LocalDate.parse("2027-01-08")
    private val state =
        UpcomingUiState(
            today = today,
            isLoading = false,
            days =
                UpcomingDaysBuilder.days(
                    forecasts =
                        listOf(
                            forecast(id = 1L, title = "blue", confidence = ReleaseConfidence.ROUGH, christmas),
                            forecast(id = 2L, title = "Frieren", ReleaseConfidence.REGULAR, christmas, january),
                            forecast(id = 3L, title = "Aria", ReleaseConfidence.REGULAR, christmas),
                        ),
                    kindFilter = RecentsKindFilter.ALL,
                    query = "",
                ),
        )

    @Test
    fun `a day lists regular works by title before the rough ones`() {
        assertEquals(
            listOf("Aria", "Frieren", "blue"),
            state.days
                .first()
                .releases
                .map { release -> release.work.title },
        )
        assertEquals(mapOf(christmas to 3, january to 1), state.releaseCounts)
    }

    @Test
    fun `the months go from the current one to two later`() {
        val last =
            state
                .reduce(UpcomingEvent.NextMonthClicked)
                .reduce(UpcomingEvent.NextMonthClicked)

        assertFalse(state.hasPreviousMonth)
        assertEquals(state, state.reduce(UpcomingEvent.PreviousMonthClicked))
        assertEquals(YearMonth.parse("2027-02"), last.month)
        assertFalse(last.hasNextMonth)
        assertEquals(last, last.reduce(UpcomingEvent.NextMonthClicked))
        assertEquals(YearMonth.parse("2027-01"), last.reduce(UpcomingEvent.PreviousMonthClicked).month)
    }

    @Test
    fun `the list follows the month and the selected day`() {
        val next = state.reduce(UpcomingEvent.NextMonthClicked)
        val selected = next.reduce(UpcomingEvent.DayClicked(january))

        assertEquals(listOf(christmas), state.shownDays.map { day -> day.date })
        assertEquals(listOf(january), next.shownDays.map { day -> day.date })
        assertEquals(january, selected.selectedDay)
        assertNull(selected.reduce(UpcomingEvent.DayClicked(january)).selectedDay)
        assertNull(selected.reduce(UpcomingEvent.WholeMonthClicked).selectedDay)
        assertNull(selected.reduce(UpcomingEvent.PreviousMonthClicked).selectedDay)
    }

    @Test
    fun `a day without releases cannot be selected`() {
        assertEquals(state, state.reduce(UpcomingEvent.DayClicked(today)))
    }

    @Test
    fun `events for the library leave the calendar alone and a shown notice goes away`() {
        val noticed = state.copy(libraryUpdateNotice = UpdatesLibraryNotice.STARTED)
        val isUntouched =
            listOf(
                UpcomingEvent.QueryChanged("blue"),
                UpcomingEvent.KindFilterChanged(RecentsKindFilter.NOVEL),
                UpcomingEvent.Resumed,
                UpcomingEvent.LibraryUpdateRequested,
                UpcomingEvent.LibraryUpdateCancelled,
            ).all { event -> state.reduce(event) == state }

        assertTrue(isUntouched)
        assertNull(noticed.reduce(UpcomingEvent.LibraryUpdateNoticeShown).libraryUpdateNotice)
    }

    private fun forecast(
        id: Long,
        title: String,
        confidence: ReleaseConfidence,
        vararg dates: LocalDate,
    ): UpcomingForecast =
        UpcomingForecast(
            work =
                RecentsWork(
                    id = id,
                    key = WorkKey(sourceId = 1L, path = "/$id"),
                    title = title,
                    kind = MediaKind.MANGA,
                    coverUrl = null,
                    isFavorite = true,
                ),
            forecast =
                ReleaseForecast(
                    intervalDays = 7,
                    confidence = confidence,
                    releases = dates.map { date -> PredictedRelease(date = date, chapterNumber = null) },
                ),
        )
}
