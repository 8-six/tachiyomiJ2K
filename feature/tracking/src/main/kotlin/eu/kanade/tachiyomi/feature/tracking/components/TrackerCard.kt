package eu.kanade.tachiyomi.feature.tracking.components

import android.content.ClipData
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedCard
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiVerticalDivider
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import kotlinx.coroutines.launch

const val TRACKER_CARD_TAG = "tracker_card_"
const val TRACKER_ADD_TAG = "tracker_add_"
const val TRACKER_STATUS_TAG = "tracker_status_"
const val TRACKER_CHAPTERS_TAG = "tracker_chapters_"
const val TRACKER_SCORE_TAG = "tracker_score_"
const val TRACKER_MENU_TAG = "tracker_menu_"

private val CardPadding = 12.dp
private val CellMinHeight = 56.dp

/**
 * J2K's tracking card: the tracker's logo and linked title, its overflow menu, and the status, chapters and score
 * cells, with the reading dates under them where the tracker keeps them.
 */
@Composable
internal fun TrackerCard(
    item: TrackerItem,
    status: TrackerCardStatus,
    actions: TrackingSheetActions,
    modifier: Modifier = Modifier,
    onOpenBrowser: () -> Unit = {},
) {
    val entry = item.entry

    TachiOutlinedCard(modifier = modifier.fillMaxWidth().testTag(TRACKER_CARD_TAG + item.syncId)) {
        Row(
            modifier = Modifier.padding(start = CardPadding, top = CardPadding, bottom = CardPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackerLogo(syncId = item.syncId, isBusy = status.isBusy)
            Column(modifier = Modifier.weight(1f).padding(horizontal = CardPadding)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                when {
                    !item.isLogged -> Text(text = stringResource(R.string.tracking_not_logged_in))
                    entry != null -> LinkedTitle(item = item, entry = entry, status = status, actions = actions)
                    else -> AddButtons(item = item, onEvent = actions.onEvent)
                }
            }

            CardTrailing(item = item, actions = actions, onOpenBrowser = onOpenBrowser)
        }

        if (entry != null) {
            TachiDivider()
            EntryCells(item = item, entry = entry, onEvent = actions.onEvent)
        }
    }
}

@Composable
private fun CardTrailing(
    item: TrackerItem,
    actions: TrackingSheetActions,
    onOpenBrowser: () -> Unit,
) {
    val entry = item.entry

    when {
        !item.isLogged -> {
            TachiTextButton(
                onClick = { actions.onEvent(TrackingSheetEvent.LoginClicked(item.syncId)) },
                modifier = Modifier.padding(end = CardPadding / 2),
            ) {
                Text(text = stringResource(R.string.tracking_log_in))
            }
        }

        entry != null -> {
            EntryMenu(item = item, entry = entry, onEvent = actions.onEvent, onOpenBrowser = onOpenBrowser)
        }
    }
}

@Composable
private fun AddButtons(
    item: TrackerItem,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    // Under the tracker's name, so a long label never squeezes the name: the text lines up with the name above it.
    Row(verticalAlignment = Alignment.CenterVertically) {
        TachiTextButton(
            onClick = { onEvent(TrackingSheetEvent.AddClicked(item.syncId)) },
            contentPadding = PaddingValues(end = CardPadding),
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = TachiTokens.TouchTarget)
                    .testTag(TRACKER_ADD_TAG + item.syncId),
        ) {
            Text(text = stringResource(R.string.tracking_add))
        }

        if (item.isPrivateSupported) {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_add_tracking_private_24dp),
                contentDescription = stringResource(R.string.tracking_add_privately),
                onClick = { onEvent(TrackingSheetEvent.AddClicked(syncId = item.syncId, isPrivate = true)) },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkedTitle(
    item: TrackerItem,
    entry: TrackedEntry,
    status: TrackerCardStatus,
    actions: TrackingSheetActions,
) {
    val copy = rememberCopy()

    Row(
        modifier =
            Modifier
                .heightIn(min = TachiTokens.TouchTarget)
                .combinedClickable(
                    role = Role.Button,
                    onLongClick = { copy(entry.title) },
                    onClick = { actions.onEvent(TrackingSheetEvent.TitleClicked(item.syncId)) },
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.isPrivate) {
            Icon(
                painter = painterResource(R.drawable.ic_public_off_24dp),
                contentDescription = stringResource(R.string.tracking_tracked_privately),
                modifier = Modifier.padding(end = 4.dp).size(18.dp),
            )
        }

        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (status.isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EntryMenu(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
    onOpenBrowser: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val copy = rememberCopy()

    Box {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.tracking_options),
            onClick = { isOpen = true },
            modifier = Modifier.testTag(TRACKER_MENU_TAG + item.syncId),
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (entry.url.isNotBlank()) {
                MenuItem(R.string.tracking_open_in_browser) {
                    isOpen = false
                    onOpenBrowser()
                    uriHandler.openUri(entry.url)
                }

                MenuItem(R.string.tracking_copy_link) {
                    isOpen = false
                    copy(entry.url)
                }
            }

            if (item.isPrivateSupported) {
                MenuItem(if (entry.isPrivate) R.string.tracking_track_publicly else R.string.tracking_track_privately) {
                    isOpen = false
                    onEvent(TrackingSheetEvent.PrivateToggled(item.syncId))
                }
            }

            MenuItem(R.string.tracking_remove) {
                isOpen = false
                onEvent(TrackingSheetEvent.RemoveClicked(item.syncId))
            }
        }
    }
}

@Composable
private fun MenuItem(
    label: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(text = { Text(text = stringResource(label)) }, onClick = onClick)
}

@Composable
private fun EntryCells(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        MainCells(item = item, entry = entry, onEvent = onEvent)

        if (item.hasReadingDates) {
            TachiDivider()
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                DateCell(
                    syncId = item.syncId,
                    date = TrackDate.STARTED,
                    dates = ReadingDateValue(millis = entry.startedAt, suggestion = entry.startSuggestion),
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
                TachiVerticalDivider()
                DateCell(
                    syncId = item.syncId,
                    date = TrackDate.FINISHED,
                    dates = ReadingDateValue(millis = entry.finishedAt, suggestion = entry.finishSuggestion),
                    onEvent = onEvent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MainCells(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        TrackCell(
            label = stringResource(R.string.tracking_status),
            value = statusText(entry.status),
            onClick = { onEvent(TrackingSheetEvent.StatusClicked(item.syncId)) },
            modifier = Modifier.weight(1f).testTag(TRACKER_STATUS_TAG + item.syncId),
        )
        TachiVerticalDivider()
        TrackCell(
            label = stringResource(R.string.tracking_chapters),
            value = chaptersText(entry),
            onClick = { onEvent(TrackingSheetEvent.ChaptersClicked(item.syncId)) },
            modifier = Modifier.weight(1f).testTag(TRACKER_CHAPTERS_TAG + item.syncId),
        )

        if (item.scores.isNotEmpty()) {
            TachiVerticalDivider()
            TrackCell(
                label = stringResource(R.string.tracking_score),
                value = entry.score ?: "-",
                onClick = { onEvent(TrackingSheetEvent.ScoreClicked(item.syncId)) },
                modifier = Modifier.weight(1f).testTag(TRACKER_SCORE_TAG + item.syncId),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun chaptersText(entry: TrackedEntry): String =
    when {
        entry.totalChapters > 0 && entry.lastChapterRead >= entry.totalChapters -> {
            stringResource(R.string.tracking_all_chapters_read)
        }

        entry.totalChapters > 0 -> {
            stringResource(R.string.tracking_chapter_x_of_y, entry.lastChapterRead, entry.totalChapters)
        }

        entry.lastChapterRead > 0 -> {
            stringResource(R.string.tracking_chapter_x, entry.lastChapterRead)
        }

        else -> {
            stringResource(R.string.tracking_not_started)
        }
    }

@Composable
internal fun TrackCell(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    Column(
        modifier =
            modifier
                .heightIn(min = CellMinHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        supporting?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    return remember(clipboard, scope) {
        { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(text, text))) } }
    }
}
