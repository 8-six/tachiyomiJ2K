package eu.kanade.tachiyomi.feature.recents.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.recents.R

/** J2K's `DateItem` header: "Fetched today · 3 series", with the library's last update on the first. */
@Suppress("LongParameterList") // The day, its count, the clock and the first-header timestamp.
@Composable
internal fun UpdatesDayHeader(
    day: Long,
    seriesCount: Int,
    now: Long,
    modifier: Modifier = Modifier,
    lastUpdatedAt: Long = 0L,
    isFirst: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val relative =
        DateUtils
            .getRelativeTimeSpanString(day, now, DateUtils.DAY_IN_MILLIS)
            .toString()
            .replaceFirstChar { char -> char.lowercase(locale) }

    val fetched = stringResource(R.string.recents_fetched, relative)
    val header = pluralStringResource(id = R.plurals.recents_series_on_day, count = seriesCount, fetched, seriesCount)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                    end = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                    top = LocalTachiSpacing.current.scaled(16.dp),
                    bottom = LocalTachiSpacing.current.scaled(4.dp),
                ),
    ) {
        if (isFirst && lastUpdatedAt > 0L) {
            Text(
                text =
                    stringResource(
                        R.string.recents_last_update_info,
                        timeSpan(time = lastUpdatedAt, now = now),
                    ),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = LocalTachiSpacing.current.scaled(2.dp)),
            )
        }

        Text(
            text = header,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier
                    .padding(top = if (isFirst && lastUpdatedAt > 0L) LocalTachiSpacing.current.scaled(6.dp) else 0.dp)
                    .semantics { heading() },
        )
    }
}
