package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_STATUS_TAG = "tracker_status_"
const val TRACKER_CHAPTERS_TAG = "tracker_chapters_"
const val TRACKER_SCORE_TAG = "tracker_score_"
const val TRACKER_LESS_TAG = "tracker_less_"
const val TRACKER_MORE_TAG = "tracker_more_"

private val ScoreIcon = 16.dp

// Room for the star and two digits, so the dates line up between trackers.
private val ScoreWidth = 72.dp

/** A linked tracker's status and chapters. */
@Composable
internal fun TrackerProgress(
    syncId: Int,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = LocalTachiSpacing.current.scaled(TrackerRowEdge)

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .testTag(TRACKER_STATUS_TAG + syncId)
                    .clickable(role = Role.Button) { onEvent(TrackingSheetEvent.StatusClicked(syncId)) }
                    .padding(end = LocalTachiSpacing.current.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackerValue(
                label = stringResource(R.string.tracking_status),
                value = statusText(entry.status),
                modifier = Modifier.weight(1f).padding(start = edge),
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ChapterStepper(syncId = syncId, entry = entry, onEvent = onEvent)
    }
}

/** A linked tracker's score and reading dates, whichever of them it keeps. */
@Composable
internal fun ScoreAndDates(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val edge = LocalTachiSpacing.current.scaled(TrackerRowEdge)

    Row(modifier = modifier.fillMaxWidth()) {
        if (item.scores.isNotEmpty()) {
            TrackerValue(
                label = stringResource(R.string.tracking_score),
                value = entry.score ?: "–",
                icon = ImageVector.vectorResource(R.drawable.ic_star_outline_24dp),
                modifier =
                    Modifier
                        .alignByBaseline()
                        .testTag(TRACKER_SCORE_TAG + item.syncId)
                        .clickable(role = Role.Button) { onEvent(TrackingSheetEvent.ScoreClicked(item.syncId)) }
                        .widthIn(min = ScoreWidth)
                        .padding(start = edge, end = LocalTachiSpacing.current.small),
            )
        }

        if (item.hasReadingDates) {
            DateCell(
                syncId = item.syncId,
                date = TrackDate.STARTED,
                dates = ReadingDateValue(millis = entry.startedAt, suggestion = entry.startSuggestion),
                onEvent = onEvent,
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
            DateCell(
                syncId = item.syncId,
                date = TrackDate.FINISHED,
                dates = ReadingDateValue(millis = entry.finishedAt, suggestion = entry.finishSuggestion),
                onEvent = onEvent,
                modifier = Modifier.weight(1f).alignByBaseline(),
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
        ChapterCount(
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

// Between its two buttons it needs no label to be read; a screen reader still hears what it is.
@Composable
private fun ChapterCount(
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.tracking_chapters)

    Box(
        modifier =
            modifier
                .sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "$label: $value" },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = value, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** A value of a tracker's card under its [label], read as one by a screen reader. */
@Composable
internal fun TrackerValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    icon: ImageVector? = null,
) {
    val spacing = LocalTachiSpacing.current

    Column(
        modifier =
            modifier
                .heightIn(min = spacing.rowHeight)
                .padding(vertical = spacing.small)
                .semantics { contentDescription = "$label: $value" },
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { image ->
                Icon(
                    imageVector = image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(ScoreIcon),
                )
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
}
