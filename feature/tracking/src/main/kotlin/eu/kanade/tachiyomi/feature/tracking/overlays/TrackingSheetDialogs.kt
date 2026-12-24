package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.statusText
import eu.kanade.tachiyomi.feature.tracking.state.ReadingDates
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackedEntry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem
import eu.kanade.tachiyomi.feature.tracking.state.TrackingDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState
import eu.kanade.tachiyomi.feature.tracking.state.item
import java.time.ZoneId

const val TRACKING_REMOVE_ALSO_TAG = "tracking_remove_also"
const val TRACKING_REPLACE_REMOVE_TAG = "tracking_replace_remove"
const val TRACKING_REPLACE_KEEP_TAG = "tracking_replace_keep"

/** The dialog that the tracking sheet shows over itself, for a linked tracker. */
@Composable
internal fun TrackingSheetDialog(
    state: TrackingSheetUiState,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    val dialog = state.dialog
    val item = dialog?.let { state.item(it.syncId) }
    val entry = item?.entry
    val dismiss = { onEvent(TrackingSheetEvent.DialogDismissed) }

    if (dialog is TrackingDialog.Login && item != null) {
        CredentialsDialog(
            serviceName = item.name,
            isEmail = item.syncId == TrackerIds.KITSU,
            isBusy = item.syncId in state.busy,
            onSubmit = { username, password ->
                onEvent(TrackingSheetEvent.CredentialsSubmitted(username = username, password = password))
            },
            onDismiss = dismiss,
        )
    }

    if (dialog == null || item == null || entry == null) return

    when (dialog) {
        // Shown above, with no linked entry.
        is TrackingDialog.Login -> {}

        is TrackingDialog.Status -> {
            StatusDialog(item = item, entry = entry, onEvent = onEvent)
        }

        is TrackingDialog.Score -> {
            ChoiceDialog(
                title = stringResource(R.string.tracking_score),
                options = item.scores,
                selectedIndex = entry.scoreIndex,
                onPick = { index -> onEvent(TrackingSheetEvent.ScorePicked(index)) },
                onDismiss = dismiss,
            )
        }

        is TrackingDialog.Chapters -> {
            ChaptersDialog(
                current = entry.lastChapterRead,
                total = entry.totalChapters,
                onPick = { chapters -> onEvent(TrackingSheetEvent.ChaptersPicked(chapters)) },
                onDismiss = dismiss,
            )
        }

        is TrackingDialog.ReadingDate -> {
            ReadingDateDialog(date = dialog.date, entry = entry, onEvent = onEvent)
        }

        is TrackingDialog.Remove -> {
            RemoveDialog(item = item, onEvent = onEvent)
        }

        is TrackingDialog.Replace -> {
            ReplaceDialog(
                item = item,
                oldTitle = entry.title,
                newTitle =
                    state.search
                        ?.results
                        ?.getOrNull(dialog.resultIndex)
                        ?.title
                        .orEmpty(),
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun StatusDialog(
    item: TrackerItem,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    val labels = item.statuses.map { option -> statusText(option.label) }

    ChoiceDialog(
        title = stringResource(R.string.tracking_status),
        options = labels,
        selectedIndex = item.statuses.indexOfFirst { option -> option.label == entry.status },
        onPick = { index -> onEvent(TrackingSheetEvent.StatusPicked(item.statuses[index].value)) },
        onDismiss = { onEvent(TrackingSheetEvent.DialogDismissed) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingDateDialog(
    date: TrackDate,
    entry: TrackedEntry,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    val (current, suggestion) =
        when (date) {
            TrackDate.STARTED -> entry.startedAt to entry.startSuggestion
            TrackDate.FINISHED -> entry.finishedAt to entry.finishSuggestion
        }

    // J2K opens on the date set, else on the suggested one, else on today.
    val initial = current.takeIf { it > 0L } ?: suggestion ?: System.currentTimeMillis()
    val pickerState =
        rememberDatePickerState(initialSelectedDateMillis = ReadingDates.toPicker(initial, ZoneId.systemDefault()))

    DatePickerDialog(
        onDismissRequest = { onEvent(TrackingSheetEvent.DialogDismissed) },
        confirmButton = {
            TextButton(
                onClick = { pickerState.selectedDateMillis?.let { onEvent(TrackingSheetEvent.DatePicked(it)) } },
                enabled = pickerState.selectedDateMillis != null,
                modifier = Modifier.testTag(TRACKING_DIALOG_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.tracking_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(TrackingSheetEvent.DialogDismissed) }) {
                Text(text = stringResource(R.string.tracking_cancel))
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text =
                        stringResource(
                            when (date) {
                                TrackDate.STARTED -> R.string.tracking_started_reading_date
                                TrackDate.FINISHED -> R.string.tracking_finished_reading_date
                            },
                        ),
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                )
            },
        )
    }
}

@Composable
private fun RemoveDialog(
    item: TrackerItem,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    // J2K ticks "Also remove from" by default where the tracker can remove.
    var isAlsoFromService by rememberSaveable { mutableStateOf(item.isRemovableFromService) }

    TachiAlertDialog(
        onDismissRequest = { onEvent(TrackingSheetEvent.DialogDismissed) },
        title = { Text(text = stringResource(R.string.tracking_remove_title)) },
        text =
            if (item.isRemovableFromService) {
                {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = TachiTokens.TouchTarget)
                                .testTag(TRACKING_REMOVE_ALSO_TAG)
                                .toggleable(
                                    value = isAlsoFromService,
                                    role = Role.Checkbox,
                                    onValueChange = { isAlsoFromService = it },
                                ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isAlsoFromService, onCheckedChange = null)
                        Text(
                            text = stringResource(R.string.tracking_remove_also_from, item.name),
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            } else {
                null
            },
        confirmButton = {
            TextButton(
                onClick = { onEvent(TrackingSheetEvent.RemoveConfirmed(isAlsoFromService)) },
                modifier = Modifier.testTag(TRACKING_DIALOG_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.tracking_remove))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(TrackingSheetEvent.DialogDismissed) }) {
                Text(text = stringResource(R.string.tracking_cancel))
            }
        },
    )
}

@Composable
private fun ReplaceDialog(
    item: TrackerItem,
    oldTitle: String,
    newTitle: String,
    onEvent: (TrackingSheetEvent) -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(TrackingSheetEvent.DialogDismissed) },
        title = { Text(text = stringResource(R.string.tracking_replace_title)) },
        text = {
            Column {
                TextButton(
                    onClick = { onEvent(TrackingSheetEvent.ReplaceChosen(isRemovingOld = true)) },
                    modifier = Modifier.fillMaxWidth().testTag(TRACKING_REPLACE_REMOVE_TAG),
                ) {
                    Text(
                        text = stringResource(R.string.tracking_replace_remove_old, oldTitle, item.name, newTitle),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                TextButton(
                    onClick = { onEvent(TrackingSheetEvent.ReplaceChosen(isRemovingOld = false)) },
                    modifier = Modifier.fillMaxWidth().testTag(TRACKING_REPLACE_KEEP_TAG),
                ) {
                    Text(
                        text = stringResource(R.string.tracking_replace_keep_both, item.name),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(TrackingSheetEvent.DialogDismissed) }) {
                Text(text = stringResource(R.string.tracking_cancel))
            }
        },
    )
}
