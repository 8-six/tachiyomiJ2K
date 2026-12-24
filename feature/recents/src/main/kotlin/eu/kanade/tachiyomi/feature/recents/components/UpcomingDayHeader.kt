package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.recents.R
import java.time.LocalDate

/** "Today · Tuesday, December 22"; [onShowMonth] is set while the list is narrowed to this day. */
@Composable
internal fun UpcomingDayHeader(
    date: LocalDate,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onShowMonth: (() -> Unit)? = null,
) {
    val label = rememberUpcomingDates().day(date)
    val text =
        when (date) {
            today -> stringResource(R.string.recents_today_date, label)
            today.plusDays(1) -> stringResource(R.string.recents_tomorrow_date, label)
            else -> label
        }

    val top = LocalTachiSpacing.current.scaled(8.dp)
    val bottom = LocalTachiSpacing.current.scaled(4.dp)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .padding(
                    start = LocalTachiSpacing.current.scaled(RecentsRowHorizontal),
                    end = LocalTachiSpacing.current.scaled(4.dp),
                ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier =
                Modifier
                    .weight(1f)
                    .alignByBaseline()
                    .padding(top = top, bottom = bottom)
                    .semantics { heading() },
        )

        onShowMonth?.let { onClick ->
            TachiTextButton(onClick = onClick, modifier = Modifier.alignByBaseline()) {
                Text(text = stringResource(R.string.recents_show_whole_month))
            }
        }
    }
}
