package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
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
        DateValue(
            label = label,
            dates = dates,
            onClick = {
                if (isSet) isMenuOpen = true else onEvent(TrackingSheetEvent.DateEditClicked(syncId, date))
            },
            modifier = Modifier.testTag(TRACKER_DATE_TAG + date.name + "_" + syncId),
        )

        TachiDropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            TrackingMenuItem(
                label = R.string.tracking_edit,
                icon = rememberVectorPainter(Icons.Filled.Edit),
                onClick = {
                    isMenuOpen = false
                    onEvent(TrackingSheetEvent.DateEditClicked(syncId, date))
                },
            )

            if (dates.suggestion != null) {
                TrackingMenuItem(
                    label = R.string.tracking_use_suggested_date,
                    icon = rememberVectorPainter(Icons.Filled.DateRange),
                    onClick = {
                        isMenuOpen = false
                        onEvent(TrackingSheetEvent.DateSuggestionUsed(syncId, date))
                    },
                )
            }

            TrackingMenuItem(
                label = R.string.tracking_remove,
                icon = rememberVectorPainter(Icons.Filled.Delete),
                onClick = {
                    isMenuOpen = false
                    onEvent(TrackingSheetEvent.DateRemoved(syncId, date))
                },
            )
        }
    }
}

// The date once there is one, else what it would be; a screen reader hears both.
@Composable
private fun DateValue(
    label: String,
    dates: ReadingDateValue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val colors = MaterialTheme.colorScheme
    val value = dates.millis.takeIf { it > 0L }?.let(::formatDate)
    val suggestion = dates.suggestion?.let { stringResource(R.string.tracking_suggested_date, formatDate(it)) }
    val description = listOfNotNull("$label: ${value ?: "-"}", suggestion).joinToString()

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = spacing.control)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description }
                .padding(horizontal = spacing.scaled(TrackerRowEdge), vertical = spacing.extraSmall),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = value ?: label,
            style = MaterialTheme.typography.bodySmall,
            color = if (value == null) colors.onSurfaceVariant else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        suggestion?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
