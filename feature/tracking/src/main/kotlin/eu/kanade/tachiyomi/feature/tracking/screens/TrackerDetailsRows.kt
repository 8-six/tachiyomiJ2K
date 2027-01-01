package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.tracking.components.RowDefault
import eu.kanade.tachiyomi.feature.tracking.components.SettingsButtonsRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.tracking.components.SettingsValueRow
import eu.kanade.tachiyomi.feature.tracking.components.labelOf
import eu.kanade.tachiyomi.feature.tracking.components.orderSummary
import eu.kanade.tachiyomi.feature.tracking.components.titleRes
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import eu.kanade.tachiyomi.feature.tracking.state.isEnabled
import eu.kanade.tachiyomi.feature.tracking.state.items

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
        default = option.isEnabledByDefault,
    )
}

/** An ordered list's row: what is on, first to last. */
@Composable
internal fun OrderItem(
    order: TrackerDetailsOrder,
    state: TrackerDetailsUiState,
    onEvent: (TrackerDetailsEvent) -> Unit,
) {
    val defaults = state.settings.orderDefaults[order]
    val isModified = defaults != null && state.settings.items(order) != defaults

    ValueItem(
        dialog = order.dialog,
        titleRes = order.titleRes(),
        value = orderSummary(order, state),
        onEvent = onEvent,
        default =
            RowDefault(label = null) { onEvent(TrackerDetailsEvent.OrderSaved(order, defaults.orEmpty())) }
                .takeIf { isModified },
    )
}

@Suppress("LongParameterList") // The texts of the row, the picker it opens and its default.
@Composable
internal fun ValueItem(
    dialog: TrackerDetailsDialog,
    @StringRes titleRes: Int,
    value: String,
    onEvent: (TrackerDetailsEvent) -> Unit,
    @StringRes summaryRes: Int? = null,
    default: RowDefault? = null,
) {
    SettingsValueRow(
        titleRes = titleRes,
        summaryRes = summaryRes,
        value = value,
        onClick = { onEvent(TrackerDetailsEvent.DialogOpened(dialog)) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + dialog.name),
        default = default,
    )
}

/** One of a few [choices], each a stored value with its label, picked on the card itself. */
@Suppress("UnstableCollections", "LongParameterList") // The choices are constants; the picked value and its default.
@Composable
internal fun ButtonsItem(
    tag: String,
    @StringRes titleRes: Int,
    choices: List<Pair<String, Int>>,
    value: String,
    defaultValue: String,
    onPick: (String) -> Unit,
) {
    SettingsButtonsRow(
        titleRes = titleRes,
        options = choices.map { (_, label) -> stringResource(label) },
        selected = choices.indexOfFirst { (key, _) -> key == value }.coerceAtLeast(0),
        onSelect = { index -> onPick(choices[index].first) },
        modifier = Modifier.testTag(TRACKER_DETAILS_ROW_TAG + tag),
        default =
            RowDefault(stringResource(choices.labelOf(defaultValue))) { onPick(defaultValue) }
                .takeIf { value != defaultValue },
    )
}
