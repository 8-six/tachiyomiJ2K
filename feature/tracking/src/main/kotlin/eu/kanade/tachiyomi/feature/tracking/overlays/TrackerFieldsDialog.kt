package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.TrackerLogo
import eu.kanade.tachiyomi.feature.tracking.components.fieldsSummary
import eu.kanade.tachiyomi.feature.tracking.components.labelRes
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.fieldTrackers
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_FIELDS_TAG = "tracker_fields_"

private val RowLogo = 32.dp

/** The trackers with what each may provide, then the picker of one tracker's details. */
@Composable
internal fun TrackerFieldsDialog(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val trackers = state.fieldTrackers()
    val picking = trackers.firstOrNull { it.syncId == state.fieldsTracker }

    if (picking != null) {
        MultiChoiceDialog(
            title = stringResource(R.string.tracker_details_from, picking.name),
            options = TrackWorkMetadata.Field.entries.map { it.key to stringResource(it.labelRes) },
            initial =
                TrackWorkMetadata.Field
                    .fromKeys(picking.keys)
                    .map { it.key }
                    .toSet(),
            onSave = { keys -> onEvent(TrackerDetailsEvent.TrackerFieldsPicked(picking.syncId, keys)) },
            onDismiss = { onEvent(TrackerDetailsEvent.DialogDismissed) },
        )
    } else {
        TachiAlertDialog(
            onDismissRequest = { onEvent(TrackerDetailsEvent.DialogDismissed) },
            title = { Text(text = stringResource(R.string.tracker_details_by_tracker)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    trackers.forEach { tracker ->
                        TachiListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { TrackerLogo(syncId = tracker.syncId, size = RowLogo) },
                            supportingContent = { Text(text = fieldsSummary(tracker.keys)) },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = TachiTokens.TouchTarget)
                                    .testTag(TRACKER_FIELDS_TAG + tracker.syncId)
                                    .clickable(role = Role.Button) {
                                        onEvent(TrackerDetailsEvent.TrackerFieldsOpened(tracker.syncId))
                                    },
                        ) {
                            Text(text = tracker.name)
                        }
                    }
                }
            },
            confirmButton = {
                TachiTextButton(onClick = { onEvent(TrackerDetailsEvent.DialogDismissed) }) {
                    Text(text = stringResource(UiR.string.ui_ok))
                }
            },
        )
    }
}
