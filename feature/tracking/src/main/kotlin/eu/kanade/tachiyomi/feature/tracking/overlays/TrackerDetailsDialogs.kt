package eu.kanade.tachiyomi.feature.tracking.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.CoverSelections
import eu.kanade.tachiyomi.feature.tracking.components.TagsModes
import eu.kanade.tachiyomi.feature.tracking.components.labelRes
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsPreferences
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState

const val TRACKER_DETAILS_FIELD_TAG = "tracker_details_field_"
const val TRACKER_DETAILS_SAVE_TAG = "tracker_details_save"

/** The pickers of the tracker details screen. */
@Composable
internal fun TrackerDetailsDialogs(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val dismiss = { onEvent(TrackerDetailsEvent.DialogDismissed) }
    val settings = state.settings

    when (state.dialog ?: return) {
        TrackerDetailsDialog.FIELDS -> {
            FieldsDialog(
                settings = settings,
                onSave = { keys -> onEvent(TrackerDetailsEvent.FieldsPicked(keys)) },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.COVER_SELECTION -> {
            ChoiceDialog(
                title = stringResource(R.string.tracker_details_cover),
                options = CoverSelections.map { (_, label) -> stringResource(label) },
                selectedIndex = CoverSelections.indexOfFirst { it.first == settings.coverSelection },
                onPick = { index -> onEvent(TrackerDetailsEvent.CoverSelectionPicked(CoverSelections[index].first)) },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.TAGS_MODE -> {
            ChoiceDialog(
                title = stringResource(R.string.tracker_details_tags_mode),
                options = TagsModes.map { (_, label) -> stringResource(label) },
                selectedIndex = TagsModes.indexOfFirst { it.first == settings.tagsMode },
                onPick = { index -> onEvent(TrackerDetailsEvent.TagsModePicked(TagsModes[index].first)) },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.MIN_TAG_RANK -> {
            val ranks =
                (0..TrackerDetailsPreferences.MAX_TAG_RANK step TrackerDetailsPreferences.TAG_RANK_STEP).toList()

            ChoiceDialog(
                title = stringResource(R.string.anilist_min_tag_rank),
                options = ranks.map { rank -> stringResource(R.string.tracker_details_percent, rank) },
                selectedIndex = ranks.indexOf(settings.minTagRank),
                onPick = { index -> onEvent(TrackerDetailsEvent.MinTagRankPicked(ranks[index])) },
                onDismiss = dismiss,
            )
        }
    }
}

@Composable
private fun FieldsDialog(
    settings: TrackerDetailsSettings,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(settings.syncedFields.map { it.key }) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.tracker_details_to_sync)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TrackWorkMetadata.Field.entries.forEach { field ->
                    val isChecked = field.key in picked

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = TachiTokens.TouchTarget)
                                .testTag(TRACKER_DETAILS_FIELD_TAG + field.key)
                                .toggleable(value = isChecked, role = Role.Checkbox) { isOn ->
                                    picked = if (isOn) picked + field.key else picked - field.key
                                },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = null)
                        Text(
                            text = stringResource(field.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(picked.toSet()) }, modifier = Modifier.testTag(TRACKER_DETAILS_SAVE_TAG)) {
                Text(text = stringResource(R.string.tracker_details_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.tracking_cancel))
            }
        },
    )
}
