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
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.CoverSelections
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverModes
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverTypes
import eu.kanade.tachiyomi.feature.tracking.components.TagsModes
import eu.kanade.tachiyomi.feature.tracking.components.labelRes
import eu.kanade.tachiyomi.feature.tracking.state.MangaBakaDetails
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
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

    val dialog = state.dialog ?: return

    when (dialog) {
        TrackerDetailsDialog.FIELDS -> {
            MultiChoiceDialog(
                title = stringResource(R.string.tracker_details_to_sync),
                options = TrackWorkMetadata.Field.entries.map { it.key to stringResource(it.labelRes) },
                initial = settings.syncedFields.map { it.key }.toSet(),
                onSave = { keys -> onEvent(TrackerDetailsEvent.FieldsPicked(keys)) },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.TRACKER_FIELDS -> {
            TrackerFieldsDialog(state = state, onEvent = onEvent)
        }

        TrackerDetailsDialog.TRACKER_ORDER,
        TrackerDetailsDialog.TITLE_ORDER,
        TrackerDetailsDialog.MANGABAKA_TITLE_ORDER,
        TrackerDetailsDialog.MANGABAKA_COVER_LANGUAGES,
        -> {
            TrackerDetailsOrder.forDialog(dialog)?.let {
                OrderedSelectionDialog(order = it, state = state, onEvent = onEvent)
            }
        }

        TrackerDetailsDialog.COVER_SELECTION,
        TrackerDetailsDialog.TAGS_MODE,
        TrackerDetailsDialog.MIN_TAG_RANK,
        -> {
            ChoicesDialog(dialog = dialog, settings = settings, onEvent = onEvent)
        }

        TrackerDetailsDialog.MANGABAKA_COVER_MODE,
        TrackerDetailsDialog.MANGABAKA_COVER_TYPE,
        TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES,
        -> {
            MangaBakaDialog(dialog = dialog, mangaBaka = settings.mangaBaka, onEvent = onEvent)
        }
    }
}

@Composable
private fun MangaBakaDialog(
    dialog: TrackerDetailsDialog,
    mangaBaka: MangaBakaDetails,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val dismiss = { onEvent(TrackerDetailsEvent.DialogDismissed) }
    val pick = { details: MangaBakaDetails -> onEvent(TrackerDetailsEvent.MangaBakaPicked(details)) }

    when (dialog) {
        TrackerDetailsDialog.MANGABAKA_COVER_MODE -> {
            ChoiceDialog(
                title = stringResource(R.string.mangabaka_cover),
                options = MangaBakaCoverModes.map { (_, label) -> stringResource(label) },
                selectedIndex = MangaBakaCoverModes.indexOfFirst { it.first == mangaBaka.coverMode },
                onPick = { index ->
                    pick(mangaBaka.copy(coverMode = MangaBakaCoverModes[index].first))
                },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.MANGABAKA_COVER_TYPE -> {
            ChoiceDialog(
                title = stringResource(R.string.mangabaka_cover_type),
                options = MangaBakaCoverTypes.map { (_, label) -> stringResource(label) },
                selectedIndex = MangaBakaCoverTypes.indexOfFirst { it.first == mangaBaka.coverType },
                onPick = { index ->
                    pick(mangaBaka.copy(coverType = MangaBakaCoverTypes[index].first))
                },
                onDismiss = dismiss,
            )
        }

        TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES -> {
            val all = MangaBakaMetadataOptions.TAG_CATEGORIES

            MultiChoiceDialog(
                title = stringResource(R.string.mangabaka_tag_categories),
                options = all.map { it to it },
                initial = mangaBaka.tagCategories.ifEmpty { all.toSet() },
                onSave = { picked ->
                    pick(mangaBaka.copy(tagCategories = picked))
                },
                onDismiss = dismiss,
            )
        }

        // The other pickers are not MangaBaka's.
        TrackerDetailsDialog.FIELDS,
        TrackerDetailsDialog.TRACKER_ORDER,
        TrackerDetailsDialog.TRACKER_FIELDS,
        TrackerDetailsDialog.COVER_SELECTION,
        TrackerDetailsDialog.TAGS_MODE,
        TrackerDetailsDialog.TITLE_ORDER,
        TrackerDetailsDialog.MIN_TAG_RANK,
        TrackerDetailsDialog.MANGABAKA_TITLE_ORDER,
        TrackerDetailsDialog.MANGABAKA_COVER_LANGUAGES,
        -> {
            // Nothing to show here.
        }
    }
}

@Composable
private fun ChoicesDialog(
    dialog: TrackerDetailsDialog,
    settings: TrackerDetailsSettings,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val dismiss = { onEvent(TrackerDetailsEvent.DialogDismissed) }

    when (dialog) {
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

        // The other pickers have dialogs of their own.
        TrackerDetailsDialog.FIELDS,
        TrackerDetailsDialog.TRACKER_ORDER,
        TrackerDetailsDialog.TRACKER_FIELDS,
        TrackerDetailsDialog.TITLE_ORDER,
        TrackerDetailsDialog.MANGABAKA_TITLE_ORDER,
        TrackerDetailsDialog.MANGABAKA_COVER_MODE,
        TrackerDetailsDialog.MANGABAKA_COVER_LANGUAGES,
        TrackerDetailsDialog.MANGABAKA_COVER_TYPE,
        TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES,
        -> {
            // Nothing to show here.
        }
    }
}

// A list of checkboxes; the callers store every option picked as none, which J2K reads as all.
@Suppress("UnstableCollections") // The options are built by the dialog that opens this one, once per opening.
@Composable
internal fun MultiChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    initial: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by rememberSaveable { mutableStateOf(initial.toList()) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (key, label) ->
                    val isChecked = key in picked

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = TachiTokens.TouchTarget)
                                .testTag(TRACKER_DETAILS_FIELD_TAG + key)
                                .toggleable(value = isChecked, role = Role.Checkbox) { isOn ->
                                    picked = if (isOn) picked + key else picked - key
                                },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = null)
                        Text(
                            text = label,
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
