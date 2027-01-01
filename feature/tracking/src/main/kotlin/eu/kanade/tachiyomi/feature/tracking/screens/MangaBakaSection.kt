package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.feature.tracking.R
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverModes
import eu.kanade.tachiyomi.feature.tracking.components.MangaBakaCoverTypes
import eu.kanade.tachiyomi.feature.tracking.components.RowDefault
import eu.kanade.tachiyomi.feature.tracking.components.SettingsCategory
import eu.kanade.tachiyomi.feature.tracking.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.tracking.state.MangaBakaDetails
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState

private val Defaults = MangaBakaDetails()

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
internal fun MangaBakaItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val mangaBaka = state.settings.mangaBaka

    SettingsCategory(R.string.mangabaka_details)
    OrderItem(order = TrackerDetailsOrder.MANGABAKA_TITLES, state = state, onEvent = onEvent)
    ButtonsItem(
        tag = "mangabaka_cover",
        titleRes = R.string.tracker_details_cover,
        choices = MangaBakaCoverModes,
        value = mangaBaka.coverMode,
        defaultValue = Defaults.coverMode,
        onPick = { mode -> onEvent(TrackerDetailsEvent.MangaBakaPicked(mangaBaka.copy(coverMode = mode))) },
    )

    // As J2K, the filters of the extra covers only show while one of them is used.
    TachiOptionalRows(isVisible = mangaBaka.isFilteringCovers) {
        CoverFilterItems(state = state, onEvent = onEvent)
    }

    TagGroupsItem(mangaBaka = mangaBaka, onEvent = onEvent)
    SwitchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_SPOILER_TAGS,
        titleRes = R.string.mangabaka_hide_spoiler_tags,
        state = state,
        onEvent = onEvent,
    )
    SwitchItem(
        option = TrackerDetailsSwitch.MANGABAKA_HIDE_EXPLICIT_TAGS,
        titleRes = R.string.mangabaka_hide_explicit_tags,
        state = state,
        onEvent = onEvent,
    )
    SettingsInfoText(R.string.mangabaka_details_info)
}

@Suppress("MultipleEmitters", "ComposeMultipleContentEmitters") // Each row is a card of the caller's group.
@Composable
private fun CoverFilterItems(
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val mangaBaka = state.settings.mangaBaka

    OrderItem(order = TrackerDetailsOrder.MANGABAKA_COVER_LANGUAGES, state = state, onEvent = onEvent)
    ButtonsItem(
        tag = "mangabaka_cover_type",
        titleRes = R.string.mangabaka_cover_type,
        choices = MangaBakaCoverTypes,
        value = mangaBaka.coverType,
        defaultValue = Defaults.coverType,
        onPick = { type -> onEvent(TrackerDetailsEvent.MangaBakaPicked(mangaBaka.copy(coverType = type))) },
    )
    SwitchItem(
        option = TrackerDetailsSwitch.MANGABAKA_COVER_SAFE_ONLY,
        titleRes = R.string.mangabaka_cover_safe_only,
        state = state,
        onEvent = onEvent,
    )
}

@Composable
private fun TagGroupsItem(
    mangaBaka: MangaBakaDetails,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val groups = MangaBakaMetadataOptions.TAG_CATEGORIES
    val picked = groups.filter { it in mangaBaka.tagCategories }
    val isLimited = picked.isNotEmpty() && picked.size < groups.size
    val all = stringResource(R.string.tracker_details_all)

    ValueItem(
        dialog = TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES,
        titleRes = R.string.mangabaka_tag_categories,
        value = if (isLimited) picked.joinToString() else all,
        onEvent = onEvent,
        default =
            RowDefault(all) {
                onEvent(TrackerDetailsEvent.MangaBakaPicked(mangaBaka.copy(tagCategories = Defaults.tagCategories)))
            }.takeIf { isLimited },
    )
}
