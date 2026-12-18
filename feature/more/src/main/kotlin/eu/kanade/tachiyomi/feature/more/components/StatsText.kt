package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import java.util.concurrent.TimeUnit

/** SManga status codes as J2K names them; unknown codes read as Unknown. */
@StringRes
internal fun statusName(code: Int): Int =
    when (code) {
        STATUS_ONGOING -> R.string.stats_status_ongoing
        STATUS_COMPLETED -> R.string.stats_status_completed
        STATUS_LICENSED -> R.string.stats_status_licensed
        STATUS_PUBLISHING_FINISHED -> R.string.stats_status_publishing_finished
        STATUS_CANCELLED -> R.string.stats_status_cancelled
        STATUS_ON_HIATUS -> R.string.stats_status_on_hiatus
        else -> R.string.stats_status_unknown
    }

@Composable
@ReadOnlyComposable
internal fun StatsLabel.text(): String =
    when (this) {
        is StatsLabel.Status -> {
            stringResource(statusName(code))
        }

        is StatsLabel.Named -> {
            name
        }

        is StatsLabel.Kind -> {
            stringResource(
                when (kind) {
                    MediaKind.MANGA -> R.string.stats_type_manga
                    MediaKind.NOVEL -> R.string.stats_type_novel
                },
            )
        }
    }

/** Read time as J2K shows it: minutes, then hours and minutes, then days and hours. */
@Composable
@ReadOnlyComposable
internal fun durationText(millis: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
    val hours = minutes / MINUTES_PER_HOUR
    val days = hours / HOURS_PER_DAY

    return when {
        days > 0 -> stringResource(R.string.stats_duration_days, days.toInt(), (hours % HOURS_PER_DAY).toInt())
        hours > 0 -> stringResource(R.string.stats_duration_hours, hours.toInt(), (minutes % MINUTES_PER_HOUR).toInt())
        else -> stringResource(R.string.stats_duration_minutes, minutes.toInt())
    }
}

private const val MINUTES_PER_HOUR = 60
private const val HOURS_PER_DAY = 24
private const val STATUS_ONGOING = 1
private const val STATUS_COMPLETED = 2
private const val STATUS_LICENSED = 3
private const val STATUS_PUBLISHING_FINISHED = 4
private const val STATUS_CANCELLED = 5
private const val STATUS_ON_HIATUS = 6
