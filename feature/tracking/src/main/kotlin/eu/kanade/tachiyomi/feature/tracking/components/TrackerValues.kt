package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_STATUS_TAG = "tracker_status_"
const val TRACKER_CHAPTERS_TAG = "tracker_chapters_"
const val TRACKER_SCORE_TAG = "tracker_score_"
const val TRACKER_LESS_TAG = "tracker_less_"
const val TRACKER_MORE_TAG = "tracker_more_"

private val ScoreIcon = 16.dp

// Room for the star and two digits, so the scores line up between trackers.
private val ScoreWidth = 40.dp

/** A linked tracker's status, chapters and score, each changed in place. */
@Composable
internal fun TrackerValues(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = LocalTachiSpacing.current.scaled(TrackerRowEdge)

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TrackerValue(
            label = stringResource(R.string.tracking_status),
            value = statusText(entry.status),
            onClick = { onEvent(TrackingSheetEvent.StatusClicked(item.syncId)) },
            modifier = Modifier.weight(1f).testTag(TRACKER_STATUS_TAG + item.syncId),
            edge = edge,
        )
        ChapterStepper(syncId = item.syncId, entry = entry, onEvent = onEvent)

        if (item.scores.isNotEmpty()) {
            TrackerValue(
                label = stringResource(R.string.tracking_score),
                value = entry.score ?: "-",
                onClick = { onEvent(TrackingSheetEvent.ScoreClicked(item.syncId)) },
                modifier = Modifier.widthIn(min = ScoreWidth + edge * 2).testTag(TRACKER_SCORE_TAG + item.syncId),
                icon = Icons.Filled.Star,
                edge = edge,
            )
        }
    }
}

@Composable
private fun ChapterStepper(
    syncId: Int,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    val hasTotal = entry.totalChapters > 0

    Row(verticalAlignment = Alignment.CenterVertically) {
        TachiIconButton(
            icon = ImageVector.vectorResource(R.drawable.ic_remove_24dp),
            contentDescription = stringResource(R.string.tracking_chapter_less),
            onClick = { onEvent(TrackingSheetEvent.ChaptersStepped(syncId = syncId, delta = -1)) },
            enabled = entry.lastChapterRead > 0,
            modifier = Modifier.testTag(TRACKER_LESS_TAG + syncId),
        )
        TrackerValue(
            label = stringResource(R.string.tracking_chapters),
            value =
                if (hasTotal) {
                    stringResource(R.string.tracking_chapters_of, entry.lastChapterRead, entry.totalChapters)
                } else {
                    entry.lastChapterRead.toString()
                },
            onClick = { onEvent(TrackingSheetEvent.ChaptersClicked(syncId)) },
            modifier = Modifier.testTag(TRACKER_CHAPTERS_TAG + syncId),
        )
        TachiIconButton(
            icon = Icons.Filled.Add,
            contentDescription = stringResource(R.string.tracking_chapter_more),
            onClick = { onEvent(TrackingSheetEvent.ChaptersStepped(syncId = syncId, delta = 1)) },
            enabled = !hasTotal || entry.lastChapterRead < entry.totalChapters,
            modifier = Modifier.testTag(TRACKER_MORE_TAG + syncId),
        )
    }
}

// The value alone, to keep the row short; a screen reader hears what it is too.
@Suppress("LongParameterList") // What it says, its action, and the look of the three cells.
@Composable
private fun TrackerValue(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    edge: Dp = 0.dp,
) {
    val spacing = LocalTachiSpacing.current
    val color = MaterialTheme.colorScheme.primary

    Row(
        modifier =
            modifier
                .heightIn(min = spacing.control)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "$label: $value" }
                .padding(horizontal = edge),
        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { image ->
            Icon(imageVector = image, contentDescription = null, tint = color, modifier = Modifier.size(ScoreIcon))
        }

        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
