package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_DATE_TAG = "tracker_date_"

/**
 * J2K's reading date cell: an unset date opens the date picker; a set one opens J2K's menu to edit it, take the
 * suggested date or remove it.
 */
@Composable
internal fun DateCell(
    syncId: Int,
    date: TrackDate,
    dates: ReadingDateValue,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val isSet = dates.millis > 0L
    val label =
        stringResource(
            when (date) {
                TrackDate.STARTED -> R.string.tracking_started_reading_date
                TrackDate.FINISHED -> R.string.tracking_finished_reading_date
            },
        )

    Box(modifier = modifier) {
        TrackCell(
            label = label,
            value = if (isSet) formatDate(dates.millis) else "-",
            supporting = dates.suggestion?.let { stringResource(R.string.tracking_suggested_date, formatDate(it)) },
            onClick = {
                if (isSet) isMenuOpen = true else onEvent(TrackingSheetEvent.DateEditClicked(syncId, date))
            },
            modifier = Modifier.testTag(TRACKER_DATE_TAG + date.name + "_" + syncId),
        )

        TachiDropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            TachiMenuItem(
                text = { Text(text = stringResource(R.string.tracking_edit)) },
                onClick = {
                    isMenuOpen = false
                    onEvent(TrackingSheetEvent.DateEditClicked(syncId, date))
                },
            )

            if (dates.suggestion != null) {
                TachiMenuItem(
                    text = { Text(text = stringResource(R.string.tracking_use_suggested_date)) },
                    onClick = {
                        isMenuOpen = false
                        onEvent(TrackingSheetEvent.DateSuggestionUsed(syncId, date))
                    },
                )
            }

            TachiMenuItem(
                text = { Text(text = stringResource(R.string.tracking_remove)) },
                onClick = {
                    isMenuOpen = false
                    onEvent(TrackingSheetEvent.DateRemoved(syncId, date))
                },
            )
        }
    }
}
