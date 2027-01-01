package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.CoverSelections
import eu.kanade.tachiyomi.feature.tracking.components.RowDefault
import eu.kanade.tachiyomi.feature.tracking.components.SettingsCategory
import eu.kanade.tachiyomi.feature.tracking.components.TagsModes
import eu.kanade.tachiyomi.feature.tracking.components.fieldsSummary
import eu.kanade.tachiyomi.feature.tracking.components.labelOf
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.fieldTrackers

private val Defaults = TrackerDetailsSettings()

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun SyncTimeItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsCategory(R.string.tracker_details_sync)
    SwitchItem(
        option = TrackerDetailsSwitch.AUTO_SYNC,
        titleRes = R.string.auto_sync_tracker_details,
        summaryRes = R.string.auto_sync_tracker_details_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.SYNC_ON_REFRESH,
        titleRes = R.string.auto_sync_tracker_details_on_refresh,
        summaryRes = R.string.auto_sync_tracker_details_on_refresh_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.OVERWRITE_EDITS,
        titleRes = R.string.tracker_details_overwrite_edits,
        summaryRes = R.string.tracker_details_overwrite_edits_summary,
        state = state,
        onEvent = onEvent,
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun SourceItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val isLimited = state.settings.syncedFields.size < TrackWorkMetadata.Field.entries.size

    SettingsCategory(R.string.tracker_details_sources)
    ValueItem(
        dialog = TrackerDetailsDialog.FIELDS,
        titleRes = R.string.tracker_details_to_sync,
        value = fieldsSummary(state.settings.fields),
        onEvent = onEvent,
        default =
            RowDefault(stringResource(R.string.tracker_details_all)) {
                onEvent(TrackerDetailsEvent.FieldsPicked(Defaults.fields))
            }.takeIf { isLimited },
    )
    OrderItem(order = TrackerDetailsOrder.TRACKERS, state = state, onEvent = onEvent)
    TrackerFieldsItem(state = state, onEvent = onEvent)
    SwitchItem(
        option = TrackerDetailsSwitch.FILL_GAPS,
        titleRes = R.string.tracker_details_fill_gaps,
        summaryRes = R.string.tracker_details_fill_gaps_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.ANONYMOUS_TRACKERS,
        titleRes = R.string.tracker_details_anonymous,
        summaryRes = R.string.tracker_details_anonymous_summary,
        state = state,
        onEvent = onEvent,
    )
}

// The trackers that provide only some details, or that every tracker provides them all.
@Composable
private fun TrackerFieldsItem(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val limited = state.fieldTrackers().filter { it.isLimited }
    val all = stringResource(R.string.tracker_details_by_tracker_all)

    ValueItem(
        dialog = TrackerDetailsDialog.TRACKER_FIELDS,
        titleRes = R.string.tracker_details_by_tracker,
        value =
            if (limited.isEmpty()) {
                all
            } else {
                stringResource(R.string.tracker_details_by_tracker_some, limited.joinToString { it.name })
            },
        onEvent = onEvent,
        default =
            RowDefault(all) {
                limited.forEach { onEvent(TrackerDetailsEvent.TrackerFieldsPicked(it.syncId, emptySet())) }
            }.takeIf { limited.isNotEmpty() },
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun CoverItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val picked = state.settings.coverSelection

    SettingsCategory(R.string.tracker_details_cover)
    ValueItem(
        dialog = TrackerDetailsDialog.COVER_SELECTION,
        titleRes = R.string.mangabaka_cover,
        summaryRes = R.string.tracker_details_cover_selection_summary,
        value = stringResource(CoverSelections.labelOf(picked)),
        onEvent = onEvent,
        default =
            RowDefault(stringResource(CoverSelections.labelOf(Defaults.coverSelection))) {
                onEvent(TrackerDetailsEvent.CoverSelectionPicked(Defaults.coverSelection))
            }.takeIf { picked != Defaults.coverSelection },
    )
    SwitchItem(
        option = TrackerDetailsSwitch.COMICK_LATEST_COVER,
        titleRes = R.string.comick_latest_cover,
        summaryRes = R.string.comick_latest_cover_summary,
        state = state,
        onEvent = onEvent,
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun TitleItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsCategory(R.string.tracker_details_titles)
    OrderItem(order = TrackerDetailsOrder.TITLES, state = state, onEvent = onEvent)
    SwitchItem(
        option = TrackerDetailsSwitch.ALTERNATIVE_TITLES,
        titleRes = R.string.tracker_details_alternative_titles,
        state = state,
        onEvent = onEvent,
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun TagItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsCategory(R.string.tracker_details_field_tags)
    ButtonsItem(
        tag = "tags_mode",
        titleRes = R.string.tracker_details_tags_mode,
        choices = TagsModes,
        value = state.settings.tagsMode,
        defaultValue = Defaults.tagsMode,
        onPick = { mode -> onEvent(TrackerDetailsEvent.TagsModePicked(mode)) },
    )
    SwitchItem(
        option = TrackerDetailsSwitch.SERIES_TYPE_TAG,
        titleRes = R.string.tracker_details_series_type_tag,
        summaryRes = R.string.tracker_details_series_type_tag_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.HIDE_SPOILER_TAGS,
        titleRes = R.string.tracker_hide_spoiler_tags,
        summaryRes = R.string.tracker_hide_spoiler_tags_summary,
        state = state,
        onEvent = onEvent,
    )
    ValueItem(
        dialog = TrackerDetailsDialog.MIN_TAG_RANK,
        titleRes = R.string.anilist_min_tag_rank,
        summaryRes = R.string.anilist_min_tag_rank_summary,
        value = stringResource(R.string.tracker_details_percent, state.settings.minTagRank),
        onEvent = onEvent,
        default =
            RowDefault(stringResource(R.string.tracker_details_percent, Defaults.minTagRank)) {
                onEvent(TrackerDetailsEvent.MinTagRankPicked(Defaults.minTagRank))
            }.takeIf { state.settings.minTagRank != Defaults.minTagRank },
    )
}
