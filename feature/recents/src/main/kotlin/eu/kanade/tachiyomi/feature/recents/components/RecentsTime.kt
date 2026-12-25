package eu.kanade.tachiyomi.feature.recents.components

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.recents.R

/** J2K's `timeSpanFromNow`: "5 minutes ago", "Yesterday", "Dec 3", or "a while ago" with no time. */
@Composable
@ReadOnlyComposable
internal fun timeSpan(
    time: Long,
    now: Long,
): String =
    when {
        time <= 0L -> stringResource(R.string.recents_a_while_ago)
        now - time in 0L until DateUtils.MINUTE_IN_MILLIS -> stringResource(R.string.recents_just_now)
        else -> DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }

// Mid-sentence the span loses its leading capital, so pt-BR reads "Lido há 5 minutos".
@Composable
@ReadOnlyComposable
internal fun timeSpan(
    @StringRes label: Int,
    time: Long,
    now: Long,
): String {
    val locale = LocalConfiguration.current.locales[0]
    val span = timeSpan(time = time, now = now).replaceFirstChar { char -> char.lowercase(locale) }

    return stringResource(label, span)
}
