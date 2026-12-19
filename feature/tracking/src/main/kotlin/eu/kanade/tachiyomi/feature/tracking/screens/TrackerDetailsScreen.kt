package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.CoverSelections
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverModes
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverTypes
import eu.kanade.tachiyomi.feature.tracking.components.SettingsCategory
import eu.kanade.tachiyomi.feature.tracking.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.tracking.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsValueRow
import eu.kanade.tachiyomi.feature.tracking.components.TagsModes
import eu.kanade.tachiyomi.feature.tracking.components.labelOf
import eu.kanade.tachiyomi.feature.tracking.components.labelRes
import eu.kanade.tachiyomi.feature.tracking.components.orderSummary
import eu.kanade.tachiyomi.feature.tracking.components.titleRes
import eu.kanade.tachiyomi.feature.tracking.overlays.TrackerDetailsDialogs
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsViewModel
import eu.kanade.tachiyomi.feature.tracking.state.isEnabled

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
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.tracker_details)) },
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.tracking_back),
                        onClick = onBack,
                    )
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            syncItems(state = state, onEvent = onEvent)
            coverItems(state = state, onEvent = onEvent)
            tagItems(state = state, onEvent = onEvent)
            mangaBakaItems(state = state, onEvent = onEvent)
        }
    }

    TrackerDetailsDialogs(state = state, onEvent = onEvent)
}

private fun LazyListScope.syncItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item(key = "sync") { SettingsCategory(R.string.tracker_details_sync) }
    switchItem(
        option = TrackerDetailsSwitch.AUTO_SYNC,
        titleRes = R.string.auto_sync_tracker_details,
        summaryRes = R.string.auto_sync_tracker_details_summary,
        state = state,
        onEvent = onEvent,
    )
    item(key = "fields") {
        SettingsValueRow(
            titleRes = R.string.tracker_details_to_sync,
            value = fieldsSummary(state.settings),
            onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.FIELDS)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "fields"),
        )
    }

    orderItem(order = TrackerDetailsOrder.TRACKERS, state = state, onEvent = onEvent)

    switchItem(
        option = TrackerDetailsSwitch.ANONYMOUS_TRACKERS,
        titleRes = R.string.tracker_details_anonymous,
        summaryRes = R.string.tracker_details_anonymous_summary,
        state = state,
        onEvent = onEvent,
    )
    switchItem(
        option = TrackerDetailsSwitch.FILL_GAPS,
        titleRes = R.string.tracker_details_fill_gaps,
        summaryRes = R.string.tracker_details_fill_gaps_summary,
        state = state,
        onEvent = onEvent,
    )
    switchItem(
        option = TrackerDetailsSwitch.SYNC_ON_REFRESH,
        titleRes = R.string.auto_sync_tracker_details_on_refresh,
        summaryRes = R.string.auto_sync_tracker_details_on_refresh_summary,
        state = state,
        onEvent = onEvent,
    )
    switchItem(
        option = TrackerDetailsSwitch.OVERWRITE_EDITS,
        titleRes = R.string.tracker_details_overwrite_edits,
        summaryRes = R.string.tracker_details_overwrite_edits_summary,
        state = state,
        onEvent = onEvent,
    )
}

private fun LazyListScope.coverItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item(key = "cover") { SettingsCategory(R.string.tracker_details_cover) }
    item(key = "cover_selection") {
        SettingsValueRow(
            titleRes = R.string.tracker_details_cover,
            value = stringResource(CoverSelections.labelOf(state.settings.coverSelection)),
            onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.COVER_SELECTION)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "cover"),
        )
    }

    item(key = "cover_info") { SettingsInfoText(R.string.tracker_details_cover_selection_summary) }
    switchItem(
        option = TrackerDetailsSwitch.COMICK_LATEST_COVER,
        titleRes = R.string.comick_latest_cover,
        summaryRes = R.string.comick_latest_cover_summary,
        state = state,
        onEvent = onEvent,
    )
}

private fun LazyListScope.tagItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item(key = "tags") { SettingsCategory(R.string.tracker_details_tags_titles) }
    item(key = "tags_mode") {
        SettingsValueRow(
            titleRes = R.string.tracker_details_tags_mode,
            value = stringResource(TagsModes.labelOf(state.settings.tagsMode)),
            onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.TAGS_MODE)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "tags_mode"),
        )
    }

    switchItem(
        option = TrackerDetailsSwitch.SERIES_TYPE_TAG,
        titleRes = R.string.tracker_details_series_type_tag,
        summaryRes = R.string.tracker_details_series_type_tag_summary,
        state = state,
        onEvent = onEvent,
    )
    switchItem(
        option = TrackerDetailsSwitch.ALTERNATIVE_TITLES,
        titleRes = R.string.tracker_details_alternative_titles,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    orderItem(order = TrackerDetailsOrder.TITLES, state = state, onEvent = onEvent)
    switchItem(
        option = TrackerDetailsSwitch.HIDE_SPOILER_TAGS,
        titleRes = R.string.tracker_hide_spoiler_tags,
        summaryRes = R.string.tracker_hide_spoiler_tags_summary,
        state = state,
        onEvent = onEvent,
    )
    item(key = "min_tag_rank") {
        SettingsValueRow(
            titleRes = R.string.anilist_min_tag_rank,
            value =
                stringResource(R.string.anilist_min_tag_rank_summary) + "\n" +
                    stringResource(R.string.tracker_details_percent, state.settings.minTagRank),
            onClick = { onEvent(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.MIN_TAG_RANK)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + "min_tag_rank"),
        )
    }
}

private fun LazyListScope.mangaBakaItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val mangaBaka = state.settings.mangaBaka

    item(key = "mangabaka") { SettingsCategory(R.string.mangabaka_details) }
    orderItem(order = TrackerDetailsOrder.MANGABAKA_TITLES, state = state, onEvent = onEvent)
    valueItem(
        dialog = TrackerDetailsDialog.MANGABAKA_COVER_MODE,
        titleRes = R.string.mangabaka_cover,
        value = { stringResource(MangaBakaCoverModes.labelOf(mangaBaka.coverMode)) },
        onEvent = onEvent,
    )

    // As J2K, the filters of the extra covers only show while one of them is used.
    if (mangaBaka.isFilteringCovers) {
        orderItem(order = TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES, state = state, onEvent = onEvent)
        valueItem(
            dialog = TrackerDetailsDialog.MANGABAKA_COVER_TYPE,
            titleRes = R.string.mangabaka_cover_type,
            value = { stringResource(MangaBakaCoverTypes.labelOf(mangaBaka.coverType)) },
            onEvent = onEvent,
        )
        switchItem(
            option = TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY,
            titleRes = R.string.mangabaka_cover_safe_only,
            summaryRes = null,
            state = state,
            onEvent = onEvent,
        )
    }

    valueItem(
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
    switchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS,
        titleRes = R.string.mangabaka_hide_spoiler_tags,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    switchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS,
        titleRes = R.string.mangabaka_hide_explicit_tags,
        summaryRes = null,
        state = state,
        onEvent = onEvent,
    )
    item(key = "mangabaka_info") { SettingsInfoText(R.string.mangabaka_details_info) }
}

// An ordered list's row: what is on, first to last.
private fun LazyListScope.orderItem(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    valueItem(
        dialog = order.dialog,
        titleRes = order.titleRes(),
        value = { orderSummary(order, state) },
        onEvent = onEvent,
    )
}

private fun LazyListScope.valueItem(
    dialog: TrackerDetailsDialog,
    @StringRes titleRes: Int,
    value: @Composable () -> String,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item(key = dialog.name) {
        SettingsValueRow(
            titleRes = titleRes,
            value = value(),
            onClick = { onEvent(TrackerDetailsEvent.DialogOpened(dialog)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + dialog.name),
        )
    }
}

@Suppress("LongParameterList") // One switch row, keyed by its option.
private fun LazyListScope.switchItem(
    option: TrackerDetailsSwitch,
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int?,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    item(key = option.name) {
        val isChecked = state.settings.isEnabled(option)

        SettingsSwitchRow(
            titleRes = titleRes,
            summaryRes = summaryRes,
            isChecked = isChecked,
            onChange = { isOn -> onEvent(TrackerDetailsEvent.Toggled(option, isOn)) },
            modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + option.name),
        )
    }
}

@Composable
private fun fieldsSummary(settings: TrackerDetailsSettings): String {
    val keys = settings.fields
    val fields = settings.syncedFields

    return if (keys.isEmpty() || fields.size == TrackWorkMetadata.Field.entries.size) {
        stringResource(R.string.tracker_details_all)
    } else {
        TrackWorkMetadata.Field.entries
            .filter { it in fields }
            .map { stringResource(it.labelRes) }
            .joinToString()
            .ifEmpty { stringResource(R.string.tracker_details_none) }
    }
}

@Preview
@Composable
private fun TrackerDetailsContentPreview() {
    TachiTheme(dynamicColor = false) {
        TrackerDetailsContent(state = TrackerDetailsUiState(), onEvent = {}, onBack = {})
    }
}
