package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class UpcomingUiState(
    val today: LocalDate,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    /** Every predicted day of the calendar, over all its months, after the search and the type chip. */
    val days: List<UpcomingDay> = emptyList(),
    val month: YearMonth = YearMonth.from(today),
    val selectedDay: LocalDate? = null,
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    val hasNovels: Boolean = false,
    val query: String = "",
    val isOutlineOnCovers: Boolean = true,
    /** Shown once, then cleared with [UpcomingEvent.LibraryUpdateNoticeShown]. */
    val libraryUpdateNotice: UpdatesLibraryNotice? = null,
) {
    val hasPreviousMonth: Boolean = month > YearMonth.from(today)
    val hasNextMonth: Boolean = month < lastUpcomingMonth(today)

    /** The rows under the calendar: the selected day, or every predicted day of [month]. */
    val shownDays: List<UpcomingDay> =
        days.filter { day -> if (selectedDay == null) YearMonth.from(day.date) == month else day.date == selectedDay }

    /** How many releases each day of the calendar has. */
    val releaseCounts: Map<LocalDate, Int> = days.associate { day -> day.date to day.releases.size }
}

/** Predictions lose their worth with distance, so the calendar ends two months after the current one. */
internal fun lastUpcomingMonth(today: LocalDate): YearMonth = YearMonth.from(today).plusMonths(2)

/** The calendar part of an event; the ones that need a repository or a preference change nothing here. */
internal fun UpcomingUiState.reduce(event: UpcomingEvent): UpcomingUiState =
    when (event) {
        UpcomingEvent.PreviousMonthClicked -> {
            if (hasPreviousMonth) copy(month = month.minusMonths(1), selectedDay = null) else this
        }

        UpcomingEvent.NextMonthClicked -> {
            if (hasNextMonth) copy(month = month.plusMonths(1), selectedDay = null) else this
        }

        is UpcomingEvent.DayClicked -> {
            when (event.date) {
                selectedDay -> copy(selectedDay = null)
                in releaseCounts -> copy(selectedDay = event.date)
                else -> this
            }
        }

        UpcomingEvent.WholeMonthClicked -> {
            copy(selectedDay = null)
        }

        UpcomingEvent.LibraryUpdateNoticeShown -> {
            copy(libraryUpdateNotice = null)
        }

        is UpcomingEvent.QueryChanged,
        is UpcomingEvent.KindFilterChanged,
        UpcomingEvent.Resumed,
        UpcomingEvent.LibraryUpdateRequested,
        UpcomingEvent.LibraryUpdateCancelled,
        -> {
            this
        }
    }
