package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.labelRes
import eu.kanade.tachiyomi.feature.tracking.state.FieldTracker
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_USED_TAG = "tracker_used"

/** One tracker of the priority list: whether it is used, and which details may come from it. */
@Composable
internal fun TrackerDialog(
    tracker: FieldTracker,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val initial = TrackWorkMetadata.Field.fromKeys(tracker.fields).map { it.key }
    var isUsed by rememberSaveable(tracker.syncId) { mutableStateOf(tracker.isUsed) }
    var picked by rememberSaveable(tracker.syncId) { mutableStateOf(initial) }
    val dismiss = { onEvent(TrackerDetailsEvent.DialogDismissed) }

    TachiAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(text = tracker.name) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                UsedRow(isUsed = isUsed, onChange = { isUsed = it })

                TrackWorkMetadata.Field.entries.forEach { field ->
                    TachiCheckRow(
                        isChecked = field.key in picked,
                        onCheckedChange = { isOn -> picked = if (isOn) picked + field.key else picked - field.key },
                        modifier = Modifier.testTag(TRACKER_DETAILS_FIELD_TAG + field.key),
                        isEnabled = isUsed,
                    ) {
                        Text(text = stringResource(field.labelRes))
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = {
                    onEvent(
                        TrackerDetailsEvent.TrackerSaved(
                            syncId = tracker.syncId,
                            isUsed = isUsed,
                            fields = picked.toSet(),
                        ),
                    )
                },
                // No details at all is what the switch is for.
                enabled = !isUsed || picked.isNotEmpty(),
                modifier = Modifier.testTag(TRACKER_DETAILS_SAVE_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = dismiss) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

@Composable
private fun UsedRow(
    isUsed: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .toggleable(value = isUsed, role = Role.Switch, onValueChange = onChange)
                .testTag(TRACKER_USED_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.tracker_details_use_tracker),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TachiSwitch(checked = isUsed)
    }
}
