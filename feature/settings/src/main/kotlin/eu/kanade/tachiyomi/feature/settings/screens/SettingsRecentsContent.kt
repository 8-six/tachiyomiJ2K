package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsRecentsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import android.R as AndroidR
import eu.kanade.tachiyomi.core.ui.R as UiR

internal const val SETTINGS_CLEAR_HISTORY_CONFIRM_TAG = "settings_clear_history_confirm"

private val DOWNLOAD_BUTTON_LABELS =
    mapOf(
        ShowRecentsDls.None to R.string.never,
        ShowRecentsDls.OnlyUnread to R.string.only_unread,
        ShowRecentsDls.OnlyDownloaded to R.string.only_downloaded,
        ShowRecentsDls.UnreadOrDownloaded to R.string.unread_or_downloaded,
        ShowRecentsDls.All to R.string.always,
    )

private val HISTORY_GROUPING_LABELS =
    mapOf(
        GroupType.BySeries to R.string.by_series,
        GroupType.ByWeek to R.string.by_week,
        GroupType.ByDay to R.string.by_day,
        GroupType.Never to R.string.never,
    )

/** What J2K's Recents options sheet held: how the page lists chapters, and the reading history. */
@Composable
fun SettingsRecentsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    SettingsScaffold(titleRes = R.string.recents, onBack = onBack, modifier = modifier) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsCategory(titleRes = R.string.recents_list)
            RecentsListRows(state = state, onEvent = onEvent, marks = marks)

            SettingsCategory(titleRes = R.string.history)
            HistoryRows(state = state, onEvent = onEvent, marks = marks)
        }
    }
}

@Composable
private fun RecentsListRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val buttons = DOWNLOAD_BUTTON_LABELS.keys.toList()

    SettingsSwitchRow(
        item = SettingsRecentsItems.collapseDay,
        checked = state.recents.isDayCollapsed,
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.DayCollapseChanged(isEnabled)) },
        marks = marks,
    )
    SettingsChoiceRow(
        item = SettingsRecentsItems.downloadButton,
        choice = state.recentsDownloadsChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.RecentsDownloadButtonChanged(buttons[index])) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsRecentsItems.sortByFetch,
        checked = state.recents.isSortedByFetch,
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.FetchSortChanged(isEnabled)) },
        marks = marks,
    )
}

@Composable
private fun HistoryRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val groupings = HISTORY_GROUPING_LABELS.keys.toList()
    var isClearing by rememberSaveable { mutableStateOf(false) }

    SettingsChoiceRow(
        item = SettingsRecentsItems.historyGrouping,
        choice = state.historyGroupingChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.HistoryGroupingChanged(groupings[index])) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsRecentsItems.collapseHistory,
        checked = state.recents.isHistoryCollapsed,
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.HistoryCollapseChanged(isEnabled)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsRecentsItems.clearHistory,
        onClick = { isClearing = true },
        marks = marks,
    )

    if (isClearing) {
        ClearHistoryDialog(
            onConfirm = {
                isClearing = false
                onEvent(SettingsEvent.HistoryClearConfirmed)
            },
            onDismiss = { isClearing = false },
        )
    }
}

@Composable
private fun ClearHistoryDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.clear_history)) },
        text = { Text(text = stringResource(R.string.clear_history_confirmation)) },
        confirmButton = {
            TachiDestructiveButton(
                onClick = onConfirm,
                modifier =
                    Modifier
                        .heightIn(min = TachiTokens.TouchTarget)
                        .testTag(SETTINGS_CLEAR_HISTORY_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_clear))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

internal fun SettingsUiState.recentsDownloadsChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = DOWNLOAD_BUTTON_LABELS.values.map(resources::getString),
        selectedIndex = DOWNLOAD_BUTTON_LABELS.keys.indexOf(recents.downloadButton),
        defaultIndex = DOWNLOAD_BUTTON_LABELS.keys.indexOf(ShowRecentsDls.All),
    )

internal fun SettingsUiState.historyGroupingChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = HISTORY_GROUPING_LABELS.values.map(resources::getString),
        selectedIndex = HISTORY_GROUPING_LABELS.keys.indexOf(recents.historyGrouping),
        defaultIndex = HISTORY_GROUPING_LABELS.keys.indexOf(GroupType.ByWeek),
    )

@Preview
@Composable
private fun SettingsRecentsPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsRecentsContent(state = SettingsUiState(), onEvent = {}, onBack = {})
    }
}
