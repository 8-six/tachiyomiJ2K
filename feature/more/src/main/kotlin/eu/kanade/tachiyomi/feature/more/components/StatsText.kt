package eu.kanade.tachiyomi.feature.more.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.more.R
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import java.util.Locale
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

        is StatsLabel.Resource -> {
            stringResource(id)
        }

        is StatsLabel.Series -> {
            stringResource(seriesTypeName(type))
        }

        is StatsLabel.Language -> {
            languageName(tag)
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

@StringRes
internal fun seriesTypeName(type: SeriesType): Int =
    when (type) {
        SeriesType.MANGA -> R.string.stats_type_manga
        SeriesType.MANHWA -> R.string.stats_series_manhwa
        SeriesType.MANHUA -> R.string.stats_series_manhua
        SeriesType.COMIC -> R.string.stats_series_comic
        SeriesType.WEBTOON -> R.string.stats_series_webtoon
    }

// A language tag in the reader's language, as J2K names source languages; "all" and odd tags stay as they are.
@Composable
@ReadOnlyComposable
private fun languageName(tag: String): String {
    val locale = LocalConfiguration.current.locales[0]
    val name = Locale.forLanguageTag(tag).getDisplayName(locale)

    return if (name.isBlank()) tag else name.replaceFirstChar { char -> char.titlecase(locale) }
}

/** Read time as J2K shows it: "1d", "2h 30min", "45s"; the zero value is "0". */
internal fun durationText(millis: Long): String {
    if (millis <= 0L) return "0"

    val days = TimeUnit.MILLISECONDS.toDays(millis)
    val hours = TimeUnit.MILLISECONDS.toHours(millis) % HOURS_PER_DAY
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % MINUTES_PER_HOUR
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % MINUTES_PER_HOUR

    return buildList {
        if (days > 0L) add("${days}d")
        if (hours > 0L) add("${hours}h")
        if (minutes > 0L && days == 0L) add("${minutes}min")
        if (seconds > 0L && days == 0L && hours == 0L) add("${seconds}s")
    }.joinToString(separator = " ")
}

private const val MINUTES_PER_HOUR = 60
private const val HOURS_PER_DAY = 24
private const val STATUS_ONGOING = 1
private const val STATUS_COMPLETED = 2
private const val STATUS_LICENSED = 3
private const val STATUS_PUBLISHING_FINISHED = 4
private const val STATUS_CANCELLED = 5
private const val STATUS_ON_HIATUS = 6
