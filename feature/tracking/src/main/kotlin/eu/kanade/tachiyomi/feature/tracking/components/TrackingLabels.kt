package eu.kanade.tachiyomi.feature.tracking.components

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackingError
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** J2K's name of a tracker status; a status without a label reads as unknown. */
@Composable
@ReadOnlyComposable
internal fun statusText(label: TrackStatusLabel?): String =
    stringResource(label?.let(StatusRes::getValue) ?: R.string.tracking_unknown_status)

/** The message of a failed tracker call, naming the tracker [serviceName]. */
internal fun Resources.errorText(
    error: TrackingError,
    serviceName: String,
): String = getString(errorRes(error), serviceName)

/** A reading date in the device's zone and form, without the year when it is this one. */
internal fun formatDate(
    millis: Long,
    now: Long = System.currentTimeMillis(),
): String {
    val zone = ZoneId.systemDefault()
    val locale = Locale.getDefault()
    val date = Instant.ofEpochMilli(millis).atZone(zone)
    val formatter =
        if (date.year == Instant.ofEpochMilli(now).atZone(zone).year) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
        } else {
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        }

    return formatter.format(date)
}

@StringRes
private fun errorRes(error: TrackingError): Int =
    when (error) {
        TrackingError.NETWORK -> R.string.tracking_error_network
        TrackingError.UNAUTHORIZED -> R.string.tracking_error_unauthorized
        TrackingError.NOT_CONFIGURED -> R.string.tracking_error_not_configured
        TrackingError.NOT_FOUND -> R.string.tracking_error_not_found
        TrackingError.LOGIN_FAILED -> R.string.tracking_error_login_failed
        TrackingError.LOGIN_EXPIRED -> R.string.tracking_error_login_expired
        TrackingError.SERVICE -> R.string.tracking_error_service
    }

// Every label has its string; a test checks that the map covers them all.
internal val StatusRes: Map<TrackStatusLabel, Int> =
    mapOf(
        TrackStatusLabel.READING to R.string.tracking_status_reading,
        TrackStatusLabel.CURRENTLY_READING to R.string.tracking_status_currently_reading,
        TrackStatusLabel.PLAN_TO_READ to R.string.tracking_status_plan_to_read,
        TrackStatusLabel.WANT_TO_READ to R.string.tracking_status_want_to_read,
        TrackStatusLabel.COMPLETED to R.string.tracking_status_completed,
        TrackStatusLabel.PAUSED to R.string.tracking_status_paused,
        TrackStatusLabel.ON_HOLD to R.string.tracking_status_on_hold,
        TrackStatusLabel.DROPPED to R.string.tracking_status_dropped,
        TrackStatusLabel.REREADING to R.string.tracking_status_rereading,
        TrackStatusLabel.UNREAD to R.string.tracking_status_unread,
        TrackStatusLabel.CONSIDERING to R.string.tracking_status_considering,
        TrackStatusLabel.READING_LIST to R.string.tracking_status_reading_list,
        TrackStatusLabel.WISH_LIST to R.string.tracking_status_wish_list,
        TrackStatusLabel.COMPLETE_LIST to R.string.tracking_status_complete_list,
        TrackStatusLabel.UNFINISHED_LIST to R.string.tracking_status_unfinished_list,
        TrackStatusLabel.ON_HOLD_LIST to R.string.tracking_status_on_hold_list,
    )
