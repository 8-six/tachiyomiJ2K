package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_CARD_TAG = "tracker_card_"

/**
 * J2K's tracking card as one group of rows: the tracker with its linked title and menu, the status and the chapters,
 * then the score and the reading dates where the tracker keeps them. Each value is changed in place.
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

        val hasLastRow = item.scores.isNotEmpty() || item.hasReadingDates

        TrackerProgress(
            syncId = item.syncId,
            entry = entry,
            onEvent = actions.onEvent,
            modifier = Modifier.tachiCardRow(isFirst = false, isLast = !hasLastRow),
        )

        if (hasLastRow) {
            ScoreAndDates(
                item = item,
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
        val privately = stringResource(R.string.tracking_private)

        Text(
            text = if (entry.isPrivate) "$privately · ${entry.title}" else entry.title,
            style = MaterialTheme.typography.bodySmall,
            color = if (status.isFailed) colors.error else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
