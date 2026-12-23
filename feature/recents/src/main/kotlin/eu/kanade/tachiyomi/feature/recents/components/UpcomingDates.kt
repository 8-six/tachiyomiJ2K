package eu.kanade.tachiyomi.feature.recents.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

internal const val DAYS_IN_WEEK = 7

/** The calendar's texts and first weekday in the locale of the app. */
@Immutable
internal class UpcomingDates(
    private val locale: Locale,
) {
    private val monthFormat = formatter("LLLLyyyy")
    private val dayFormat = formatter("EEEEdMMMM")

    /** The seven weekdays in the order the locale starts its week. */
    val weekdays: List<DayOfWeek> =
        List(DAYS_IN_WEEK) { index -> WeekFields.of(locale).firstDayOfWeek + index.toLong() }

    fun month(month: YearMonth): String = monthFormat.format(month).capitalized()

    fun day(date: LocalDate): String = dayFormat.format(date).capitalized()

    fun weekdayInitial(day: DayOfWeek): String = day.getDisplayName(TextStyle.NARROW, locale)

    /** The days of [month] in rows of a week, with null around them where another month's days would be. */
    fun weeks(month: YearMonth): List<List<LocalDate?>> {
        val firstCell = month.atDay(1).with(TemporalAdjusters.previousOrSame(weekdays.first()))

        val starts =
            generateSequence(firstCell) { date -> date.plusDays(DAYS_IN_WEEK.toLong()) }
                .takeWhile { start -> start <= month.atEndOfMonth() }
                .toList()

        return starts.map { start ->
            List(DAYS_IN_WEEK) { index ->
                start.plusDays(index.toLong()).takeIf { date -> YearMonth.from(date) == month }
            }
        }
    }

    private fun formatter(skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

    private fun String.capitalized(): String = replaceFirstChar { char -> char.titlecase(locale) }
}

@Composable
internal fun rememberUpcomingDates(): UpcomingDates {
    val locale = LocalConfiguration.current.locales[0]

    return remember(locale) { UpcomingDates(locale) }
}
