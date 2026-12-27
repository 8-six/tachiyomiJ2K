package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptions
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsEvent

@Composable
internal fun RecentsGeneralOptions(
    options: RecentsOptions,
    onEvent: (RecentsOptionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RecentsSheetTitle(text = stringResource(R.string.recents_show_download_button))
        ShowRecentsDls.entries.forEach { mode ->
            RecentsSheetRadioRow(
                label = stringResource(mode.labelRes()),
                isSelected = options.downloadButtons == mode,
                onClick = { onEvent(RecentsOptionsEvent.DownloadButtonsShown(mode)) },
            )
        }

        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_show_reset_button),
            isChecked = options.isRemoveButtonShown,
            onCheckedChange = { onEvent(RecentsOptionsEvent.RemoveButtonShown(it)) },
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_show_read_in_all),
            isChecked = options.isReadShownInAll,
            onCheckedChange = { onEvent(RecentsOptionsEvent.ReadShownInAll(it)) },
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_show_title_first),
            isChecked = options.isTitleFirst,
            onCheckedChange = { onEvent(RecentsOptionsEvent.TitleFirst(it)) },
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_uniform_covers),
            isChecked = options.isUniformCovers,
            onCheckedChange = { onEvent(RecentsOptionsEvent.UniformCovers(it)) },
            subtitle = stringResource(R.string.recents_uniform_covers_subtitle),
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_outline_on_covers),
            isChecked = options.isOutlineOnCovers,
            onCheckedChange = { onEvent(RecentsOptionsEvent.OutlineOnCovers(it)) },
        )
    }
}

@Composable
internal fun RecentsHistoryOptions(
    options: RecentsOptions,
    onEvent: (RecentsOptionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isClearDialogShown by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        RecentsSheetTitle(text = stringResource(R.string.recents_group_chapters))
        GroupType.entries.forEach { grouping ->
            RecentsSheetRadioRow(
                label = stringResource(grouping.labelRes()),
                isSelected = options.historyGrouping == grouping,
                onClick = { onEvent(RecentsOptionsEvent.HistoryGrouping(grouping)) },
            )
        }

        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_collapse_grouped),
            isChecked = options.isHistoryCollapsed,
            onCheckedChange = { onEvent(RecentsOptionsEvent.HistoryCollapsed(it)) },
        )
        TachiTextButton(
            onClick = { isClearDialogShown = true },
            modifier =
                Modifier
                    .padding(horizontal = LocalTachiSpacing.current.scaled(12.dp))
                    .heightIn(min = TachiTokens.TouchTarget),
        ) {
            Text(text = stringResource(R.string.recents_clear_history))
        }
    }

    if (isClearDialogShown) {
        RecentsClearHistoryDialog(
            onConfirm = {
                isClearDialogShown = false
                onEvent(RecentsOptionsEvent.HistoryCleared)
            },
            onDismiss = { isClearDialogShown = false },
        )
    }
}

@Composable
internal fun RecentsUpdatesOptions(
    options: RecentsOptions,
    onEvent: (RecentsOptionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_show_updated_time),
            isChecked = options.isUpdatedTimeShown,
            onCheckedChange = { onEvent(RecentsOptionsEvent.UpdatedTimeShown(it)) },
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_sort_by_fetched),
            isChecked = options.isSortedByFetch,
            onCheckedChange = { onEvent(RecentsOptionsEvent.SortedByFetch(it)) },
        )
        RecentsSheetSwitchRow(
            label = stringResource(R.string.recents_collapse_grouped),
            isChecked = options.isUpdatesCollapsed,
            onCheckedChange = { onEvent(RecentsOptionsEvent.UpdatesCollapsed(it)) },
        )
    }
}

@Composable
private fun RecentsClearHistoryDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.recents_clear_history)) },
        text = { Text(text = stringResource(R.string.recents_clear_history_message)) },
        confirmButton = {
            TachiDestructiveButton(onClick = onConfirm) { Text(text = stringResource(R.string.recents_clear)) }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(R.string.recents_cancel)) }
        },
    )
}

private fun GroupType.labelRes(): Int =
    when (this) {
        GroupType.BySeries -> R.string.recents_group_by_series
        GroupType.ByWeek -> R.string.recents_group_by_week
        GroupType.ByDay -> R.string.recents_group_by_day
        GroupType.Never -> R.string.recents_group_never
    }

private fun ShowRecentsDls.labelRes(): Int =
    when (this) {
        ShowRecentsDls.None -> R.string.recents_downloads_never
        ShowRecentsDls.OnlyUnread -> R.string.recents_downloads_only_unread
        ShowRecentsDls.OnlyDownloaded -> R.string.recents_downloads_only_downloaded
        ShowRecentsDls.UnreadOrDownloaded -> R.string.recents_downloads_unread_or_downloaded
        ShowRecentsDls.All -> R.string.recents_downloads_always
    }
