package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_CARD_TAG = "tracker_card_"

private val PrivateIcon = 14.dp

/**
 * J2K's tracking card as one group of rows: the tracker with its linked title and menu, the status, chapters and score,
 * each changed in place as in J2K's `UnifiedTrackerSheet`, and the reading dates where the tracker keeps them.
 */
@Composable
internal fun TrackerCard(
    item: TrackerItem,
    status: TrackerCardStatus,
    actions: TrackingSheetActions,
    modifier: Modifier = Modifier,
    onOpenBrowser: () -> Unit = {},
) {
    val entry = item.entry ?: return

    Column(modifier = modifier.fillMaxWidth().testTag(TRACKER_CARD_TAG + item.syncId)) {
        Row(
            modifier = Modifier.tachiCardRow(isFirst = true, isLast = false),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinkedTitle(
                item = item,
                entry = entry,
                status = status,
                actions = actions,
                modifier = Modifier.weight(1f),
            )
            TrackerMenu(item = item, entry = entry, onEvent = actions.onEvent, onOpenBrowser = onOpenBrowser)
        }

        TrackerValues(
            item = item,
            entry = entry,
            onEvent = actions.onEvent,
            modifier = Modifier.tachiCardRow(isFirst = false, isLast = !item.hasReadingDates),
        )

        if (item.hasReadingDates) {
            ReadingDates(
                syncId = item.syncId,
                entry = entry,
                onEvent = actions.onEvent,
                modifier = Modifier.tachiCardRow(isFirst = false, isLast = true),
            )
        }
    }
}

@Composable
private fun LinkedTitle(
    item: TrackerItem,
    entry: TrackedEntry,
    status: TrackerCardStatus,
    actions: TrackingSheetActions,
    modifier: Modifier = Modifier,
) {
    val copy = rememberCopy()
    val colors = MaterialTheme.colorScheme
    val color = if (status.isFailed) colors.error else colors.onSurfaceVariant

    TrackerIdentity(
        item = item,
        isBusy = status.isBusy,
        modifier =
            modifier.combinedClickable(
                role = Role.Button,
                onLongClick = { copy(entry.title) },
                onClick = { actions.onEvent(TrackingSheetEvent.TitleClicked(item.syncId)) },
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (entry.isPrivate) {
                Icon(
                    painter = painterResource(R.drawable.ic_public_off_24dp),
                    contentDescription = stringResource(R.string.tracking_tracked_privately),
                    tint = color,
                    modifier = Modifier.padding(end = LocalTachiSpacing.current.extraSmall).size(PrivateIcon),
                )
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReadingDates(
    syncId: Int,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DateCell(
            syncId = syncId,
            date = TrackDate.STARTED,
            dates = ReadingDateValue(millis = entry.startedAt, suggestion = entry.startSuggestion),
            onEvent = onEvent,
            modifier = Modifier.weight(1f),
        )
        DateCell(
            syncId = syncId,
            date = TrackDate.FINISHED,
            dates = ReadingDateValue(millis = entry.finishedAt, suggestion = entry.finishSuggestion),
            onEvent = onEvent,
            modifier = Modifier.weight(1f),
        )
    }
}
