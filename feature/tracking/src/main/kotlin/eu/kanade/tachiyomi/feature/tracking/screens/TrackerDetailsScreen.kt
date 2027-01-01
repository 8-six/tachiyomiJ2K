package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.CoverSelections
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverModes
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverTypes
import eu.kanade.tachiyomi.feature.tracking.components.SettingsCategory
import eu.kanade.tachiyomi.feature.tracking.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.tracking.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsValueRow
import eu.kanade.tachiyomi.feature.tracking.components.TagsModes
import eu.kanade.tachiyomi.feature.tracking.components.fieldsSummary
import eu.kanade.tachiyomi.feature.tracking.components.labelOf
import eu.kanade.tachiyomi.feature.tracking.components.orderSummary
import eu.kanade.tachiyomi.feature.tracking.components.titleRes
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackerDetailsDialogs
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsViewModel
import eu.kanade.tachiyomi.feature.tracking.state.fieldTrackers
import eu.kanade.tachiyomi.feature.tracking.state.isEnabled
import eu.kanade.tachiyomi.core.ui.R as UiR

const val TRACKER_DETAILS_ROW_TAG = "tracker_details_row_"

/** Settings > Tracking > Tracker details, as J2K's `SettingsTrackerDetailsController`. */
@Composable
fun TrackerDetailsScreen(
    viewModel: TrackerDetailsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    TrackerDetailsContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerDetailsContent(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiLargeScaffold(
        title = stringResource(R.string.tracker_details),
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding.withoutBottom()).fillMaxSize(),
            contentPadding = padding.onlyBottom(),
        ) {
            item {
                TachiCardGroups {
                    SyncItems(state = state, onEvent = onEvent)
                    CoverItems(state = state, onEvent = onEvent)
                    TagItems(state = state, onEvent = onEvent)
                    MangaBakaItems(state = state, onEvent = onEvent)
                }
            }
        }
    }

    TrackerDetailsDialogs(state = state, onEvent = onEvent)
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
private fun SyncItems(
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
    SettingsValueRow(
        titleRes = R.string.tracker_details_to_sync,
        value = fieldsSummary(state.settings.fields),
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.FIELDS)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "fields"),
    )

    OrderItem(order = TrackerDetailsOrder.TRACKERS, state = state, onEvent = onEvent)
    ValueItem(
        dialog = TrackerDetailsDialog.TRACKER_FIELDS,
        titleRes = R.string.tracker_details_by_tracker,
        value = { limitedTrackers(state) },
        onEvent = onEvent,
    )

    SwitchItem(
        option = TrackerDetailsSwitch.ANONYMOUS_TRACKERS,
        titleRes = R.string.tracker_details_anonymous,
        summaryRes = R.string.tracker_details_anonymous_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.FILL_GAPS,
        titleRes = R.string.tracker_details_fill_gaps,
        summaryRes = R.string.tracker_details_fill_gaps_summary,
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
private fun CoverItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsCategory(R.string.tracker_details_cover)
    SettingsValueRow(
        titleRes = R.string.tracker_details_cover,
        value = stringResource(CoverSelections.labelOf(state.settings.coverSelection)),
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.COVER_SELECTION)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "cover"),
    )

    SettingsInfoText(R.string.tracker_details_cover_selection_summary)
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
private fun TagItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsCategory(R.string.tracker_details_tags_titles)
    SettingsValueRow(
        titleRes = R.string.tracker_details_tags_mode,
        value = stringResource(TagsModes.labelOf(state.settings.tagsMode)),
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.TAGS_MODE)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "tags_mode"),
    )

    SwitchItem(
        option = TrackerDetailsSwitch.SERIES_TYPE_TAG,
        titleRes = R.string.tracker_details_series_type_tag,
        summaryRes = R.string.tracker_details_series_type_tag_summary,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.ALTERNATIVE_TITLES,
        titleRes = R.string.tracker_details_alternative_titles,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    OrderItem(order = TrackerDetailsOrder.TITLES, state = state, onEvent = onEvent)
    SwitchItem(
        option = TrackerDetailsSwitch.HIDE_SPOILER_TAGS,
        titleRes = R.string.tracker_hide_spoiler_tags,
        summaryRes = R.string.tracker_hide_spoiler_tags_summary,
        state = state,
        onEvent = onEvent,
    )
    SettingsValueRow(
        titleRes = R.string.anilist_min_tag_rank,
        summaryRes = R.string.anilist_min_tag_rank_summary,
        value = stringResource(R.string.tracker_details_percent, state.settings.minTagRank),
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.MIN_TAG_RANK)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "min_tag_rank"),
    )
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
private fun MangaBakaItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val mangaBaka = state.settings.mangaBaka

    SettingsCategory(R.string.mangabaka_details)
    OrderItem(order = TrackerDetailsOrder.MANGABAKA_TITLES, state = state, onEvent = onEvent)
    ValueItem(
        dialog = TrackerDetailsDialog.MANGABAKA_COVER_MODE,
        titleRes = R.string.mangabaka_cover,
        value = { stringResource(MangaBakaCoverModes.labelOf(mangaBaka.coverMode)) },
        onEvent = onEvent,
    )

    // As J2K, the filters of the extra covers only show while one of them is used.
    if (mangaBaka.isFilteringCovers) {
        OrderItem(order = TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES, state = state, onEvent = onEvent)
        ValueItem(
            dialog = TrackerDetailsDialog.MANGABAKA_COVER_TYPE,
            titleRes = R.string.mangabaka_cover_type,
            value = { stringResource(MangaBakaCoverTypes.labelOf(mangaBaka.coverType)) },
            onEvent = onEvent,
        )
        SwitchItem(
            option = TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY,
            titleRes = R.string.mangabaka_cover_safe_only,
            summaryRes = null,
            state = state,
            onEvent = onEvent,
        )
    }

    ValueItem(
        dialog = TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES,
        titleRes = R.string.mangabaka_tag_categories,
        value = {
            mangaBaka.tagCategories
                .takeIf { it.isNotEmpty() && it.size < MangaBakaMetadataOptions.TAG_CATEGORIES.size }
                ?.let { picked -> MangaBakaMetadataOptions.TAG_CATEGORIES.filter { it in picked }.joinToString() }
                ?: stringResource(R.string.tracker_details_all)
        },
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS,
        titleRes = R.string.mangabaka_hide_spoiler_tags,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS,
        titleRes = R.string.mangabaka_hide_explicit_tags,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    SettingsInfoText(R.string.mangabaka_details_info)
}

// An ordered list's row: what is on, first to last.
@Composable
private fun OrderItem(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    ValueItem(
        dialog = order.dialog,
        titleRes = order.titleRes(),
        value = { orderSummary(order, state) },
        onEvent = onEvent,
    )
}

@Composable
private fun ValueItem(
    dialog: TrackerDetailsDialog,
    @StringRes titleRes: Int,
    value: @Composable () -> String,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    SettingsValueRow(
        titleRes = titleRes,
        value = value(),
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(dialog)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + dialog.name),
    )
}

@Suppress("LongParameterList") // One switch row, keyed by its option.
@Composable
private fun SwitchItem(
    option: TrackerDetailsSwitch,
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int?,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val isChecked = state.settings.isEnabled(option)

    SettingsSwitchRow(
        titleRes = titleRes,
        summaryRes = summaryRes,
        isChecked = isChecked,
        onChange = { isOn -> onEvent(TrackerDetailsEvent.Toggled(option, isOn)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + option.name),
    )
}

// The trackers that provide only some details, or that every tracker provides them all.
@Composable
private fun limitedTrackers(state: TrackerDetailsUiState): String {
    val names = state.fieldTrackers().filter { it.isLimited }.joinToString { it.name }

    return if (names.isEmpty()) {
        stringResource(R.string.tracker_details_by_tracker_all)
    } else {
        stringResource(R.string.tracker_details_by_tracker_some, names)
    }
}

@Preview
@Composable
private fun TrackerDetailsContentPreview() {
    TachiTheme(dynamicColor = false) {
        TrackerDetailsContent(state = TrackerDetailsUiState(), onEvent = {}, onBack = {})
    }
}
