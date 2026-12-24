package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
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
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedCard
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

const val TRACKER_EDITOR_TAG = "tracker_editor_"
const val TRACKER_LESS_TAG = "tracker_less_"
const val TRACKER_MORE_TAG = "tracker_more_"

private val EditorLogo = 32.dp
private val ScoreIcon = 16.dp

// Room for the star and two digits, so the scores line up between trackers.
private val ScoreWidth = 44.dp

/** One linked tracker of J2K's `UnifiedTrackerSheet`: its status, chapters and score, each changed in place. */
@Composable
internal fun TrackerEditorRow(
    item: TrackerItem,
    entry: TrackedEntry,
    status: TrackerCardStatus,
    onEvent: (TrackingSheetEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    TachiOutlinedCard(modifier = modifier.fillMaxWidth().testTag(TRACKER_EDITOR_TAG + item.syncId)) {
        Column(modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small)) {
            EditorTitle(item = item, entry = entry, status = status)
            EditorValues(item = item, entry = entry, onEvent = onEvent)
        }
    }
}

@Composable
private fun EditorTitle(
    item: TrackerItem,
    entry: TrackedEntry,
    status: TrackerCardStatus,
) {
    val colors = MaterialTheme.colorScheme

    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackerLogo(syncId = item.syncId, size = EditorLogo, isBusy = status.isBusy)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = item.name, style = MaterialTheme.typography.labelLarge)
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodySmall,
                color = if (status.isFailed) colors.error else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorValues(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditorValue(
            label = stringResource(R.string.tracking_status),
            value = statusText(entry.status),
            onClick = { onEvent(TrackingSheetEvent.StatusClicked(item.syncId)) },
            modifier = Modifier.weight(1f).testTag(TRACKER_STATUS_TAG + item.syncId),
        )
        ChapterStepper(syncId = item.syncId, entry = entry, onEvent = onEvent)

        if (item.scores.isNotEmpty()) {
            EditorValue(
                label = stringResource(R.string.tracking_score),
                value = entry.score ?: "-",
                onClick = { onEvent(TrackingSheetEvent.ScoreClicked(item.syncId)) },
                modifier = Modifier.widthIn(min = ScoreWidth).testTag(TRACKER_SCORE_TAG + item.syncId),
                icon = Icons.Filled.Star,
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
        EditorValue(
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
@Composable
private fun EditorValue(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val spacing = LocalTachiSpacing.current
    val color = MaterialTheme.colorScheme.primary

    Row(
        modifier =
            modifier
                .heightIn(min = spacing.control)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = "$label: $value" }
                .padding(vertical = spacing.extraSmall),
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
