package eu.kanade.tachiyomi.feature.recents.components

import android.text.format.DateUtils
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
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.recents.R

/** J2K's `DateItem` header: "Fetched today · 3 series". */
@Composable
internal fun UpdatesDayHeader(
    day: Long,
    seriesCount: Int,
    now: Long,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val relative =
        DateUtils
            .getRelativeTimeSpanString(day, now, DateUtils.DAY_IN_MILLIS)
            .toString()
            .replaceFirstChar { char -> char.lowercase(locale) }

    val fetched = stringResource(R.string.recents_fetched, relative)

    Text(
        text = pluralStringResource(id = R.plurals.recents_series_on_day, count = seriesCount, fetched, seriesCount),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            modifier
                .padding(start = RecentsRowHorizontal, end = RecentsRowHorizontal, top = 16.dp, bottom = 4.dp)
                .semantics { heading() },
    )
}
