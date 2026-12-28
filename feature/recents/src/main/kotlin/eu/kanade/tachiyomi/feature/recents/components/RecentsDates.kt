package eu.kanade.tachiyomi.feature.recents.components

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.recents.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** The dates of the Recents pages in the language of the app. A day shows its year when it is not that of today. */
@Stable
internal class RecentsDates(
    private val locale: Locale,
    is24Hour: Boolean,
) {
    private val day = formatter("dMMMM")
    private val dayOfYear = formatter("dMMMMyyyy")
    private val month = formatter("LLLL")
    private val time = formatter(if (is24Hour) "Hm" else "hm")

    fun day(
        date: LocalDate,
        today: LocalDate = date,
    ): String = (if (date.year == today.year) day else dayOfYear).format(date)

    fun month(month: YearMonth): String = this.month.format(month).capitalized()

    fun time(time: LocalTime): String = this.time.format(time)

    // Portuguese ends its short names with a period.
    fun weekday(date: LocalDate): String =
        date.dayOfWeek
            .getDisplayName(TextStyle.SHORT, locale)
            .removeSuffix(".")
            .capitalized()

    private fun formatter(skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

    private fun String.capitalized(): String = replaceFirstChar { char -> char.titlecase(locale) }
}

@Composable
internal fun rememberRecentsDates(): RecentsDates {
    val locale = LocalConfiguration.current.locales[0]

    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)

    return remember(locale, is24Hour) { RecentsDates(locale = locale, is24Hour = is24Hour) }
}

/** The title of a day of a list: "Today", "Yesterday" or the date. */
@Composable
@ReadOnlyComposable
internal fun RecentsDates.dayTitle(
    date: LocalDate,
    today: LocalDate,
): String =
    when (date) {
        today -> stringResource(R.string.recents_today)
        today.minusDays(1) -> stringResource(R.string.recents_yesterday)
        else -> day(date = date, today = today)
    }
