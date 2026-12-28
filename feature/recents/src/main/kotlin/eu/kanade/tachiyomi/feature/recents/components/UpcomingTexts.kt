package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.UpcomingRelease

private const val DAYS_IN_WEEK = 7
private val MonthlyDays = 28..31

/** "Chapter 45", or "Next chapter" when its number is not known. */
@Composable
@ReadOnlyComposable
internal fun UpcomingRelease.chapterText(): String =
    chapterNumber?.let { number -> stringResource(R.string.recents_chapter_number, number.toString()) }
        ?: stringResource(R.string.recents_next_chapter)

/** How often the work gets a chapter: "Weekly". */
@Composable
@ReadOnlyComposable
internal fun UpcomingRelease.cadenceText(): String =
    when {
        confidence == ReleaseConfidence.ROUGH -> irregularCadence(intervalDays)
        intervalDays in MonthlyDays -> stringResource(R.string.recents_cadence_monthly)
        intervalDays % DAYS_IN_WEEK == 0 -> weekCadence(weeks = intervalDays / DAYS_IN_WEEK)
        else -> dayCadence(intervalDays)
    }

// An interval of one has a word of its own instead of a plural: "one" also covers 0 in Portuguese.
@Composable
@ReadOnlyComposable
private fun irregularCadence(days: Int): String =
    if (days == 1) {
        stringResource(R.string.recents_cadence_irregular_daily)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_irregular, count = days, days)
    }

@Composable
@ReadOnlyComposable
private fun weekCadence(weeks: Int): String =
    if (weeks == 1) {
        stringResource(R.string.recents_cadence_weekly)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_weeks, count = weeks, weeks)
    }

@Composable
@ReadOnlyComposable
private fun dayCadence(days: Int): String =
    if (days == 1) {
        stringResource(R.string.recents_cadence_daily)
    } else {
        pluralStringResource(id = R.plurals.recents_cadence_days, count = days, days)
    }
