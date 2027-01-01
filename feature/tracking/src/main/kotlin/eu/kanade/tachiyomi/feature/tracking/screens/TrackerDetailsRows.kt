package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.tracking.components.SettingsButtonsRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsValueRow
import eu.kanade.tachiyomi.feature.tracking.components.orderSummary
import eu.kanade.tachiyomi.feature.tracking.components.titleRes
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.isEnabled

@Composable
internal fun SwitchItem(
    option: TrackerDetailsSwitch,
    @StringRes titleRes: Int,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
    @StringRes summaryRes: Int? = null,
) {
    SettingsSwitchRow(
        titleRes = titleRes,
        summaryRes = summaryRes,
        isChecked = state.settings.isEnabled(option),
        onChange = { isOn -> onEvent(TrackerDetailsEvent.Toggled(option, isOn)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + option.name),
    )
}

/** An ordered list's row: what is on, first to last. */
@Composable
internal fun OrderItem(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val dialog = order.dialog ?: return

    ValueItem(
        dialog = dialog,
        titleRes = order.titleRes(),
        value = orderSummary(order, state),
        onEvent = onEvent,
    )
}

@Composable
internal fun ValueItem(
    dialog: TrackerDetailsDialog,
    @StringRes titleRes: Int,
    value: String,
    onEvent: (TrackerDetailsEvent) -> Unit,
    @StringRes summaryRes: Int? = null,
) {
    SettingsValueRow(
        titleRes = titleRes,
        summaryRes = summaryRes,
        value = value,
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(dialog)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + dialog.name),
    )
}

/** One of a few [choices], each a stored value with its label, picked on the card itself. */
@Suppress("UnstableCollections") // The choices are constants.
@Composable
internal fun ButtonsItem(
    tag: String,
    @StringRes titleRes: Int,
    choices: List<Pair<String, Int>>,
    value: String,
    onPick: (String) -> Unit,
) {
    SettingsButtonsRow(
        titleRes = titleRes,
        options = choices.map { (_, label) -> stringResource(label) },
        selected = choices.indexOfFirst { (key, _) -> key == value }.coerceAtLeast(0),
        onSelect = { index -> onPick(choices[index].first) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + tag),
    )
}
