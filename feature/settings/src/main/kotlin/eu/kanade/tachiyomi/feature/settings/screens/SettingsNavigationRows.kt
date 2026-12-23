package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/** Where the app opens, the bottom bar and the side navigation. */
@Composable
internal fun NavigationSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.navigation)
    StartingTabRow(state = state, onEvent = onEvent, marks = marks)
    SettingsSwitchRow(
        item = SettingsItems.backToStart,
        checked = state.isBackToStart,
        onCheckedChange = { onEvent(SettingsEvent.BackToStartChanged(it)) },
        marks = marks,
    )
    BottomBarRows(state = state, onEvent = onEvent, marks = marks)
    SideNavigationRows(state = state, onEvent = onEvent, marks = marks)
}

@Composable
private fun BottomBarRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = SettingsItems.novelsTab,
        choice = state.novelsTabChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.NovelsTabChanged(NOVELS_TAB_VALUES[index])) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.navLabels,
        choice = state.navLabelsChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.NavLabelsChanged(NAV_LABEL_VALUES[index])) },
        marks = marks,
    )

    SettingsSwitchRow(
        item = SettingsItems.floatingNavBar,
        checked = state.isFloatingNavBar,
        onCheckedChange = { onEvent(SettingsEvent.FloatingNavBarChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.hideBottomNav,
        checked = state.isBottomNavAutoHideEnabled,
        onCheckedChange = { onEvent(SettingsEvent.HideBottomNavOnScrollChanged(it)) },
        marks = marks,
    )
}

@Composable
private fun StartingTabRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = SettingsItems.startingTab,
        choice = state.startingTabChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.StartingTabChanged(STARTING_TAB_VALUES[index])) },
        marks = marks,
    )
}

@Composable
private fun SideNavigationRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val sideNavModes = PreferenceValues.SideNavMode.entries

    SettingsChoiceRow(
        item = SettingsItems.sideNavMode,
        choice = state.sideNavModeChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.SideNavModeChanged(sideNavModes[index])) },
        marks = marks,
    )

    SettingsSwitchRow(
        item = SettingsItems.sideNavExpanded,
        checked = state.isSideNavExpanded,
        onCheckedChange = { onEvent(SettingsEvent.SideNavExpandedChanged(it)) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.sideNavIconAlignment,
        choice = state.sideNavAlignmentChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.SideNavIconAlignmentChanged(ALIGNMENT_VALUES[index])) },
        marks = marks,
    )
}

@Composable
internal fun ShortcutsSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.app_shortcuts)
    SettingsSwitchRow(
        item = SettingsItems.seriesShortcuts,
        checked = state.isSeriesInShortcuts,
        onCheckedChange = { onEvent(SettingsEvent.SeriesShortcutsChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.sourcesShortcuts,
        checked = state.isSourcesInShortcuts,
        onCheckedChange = { onEvent(SettingsEvent.SourcesShortcutsChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.chapterShortcuts,
        checked = state.isChapterOpenedFromShortcuts,
        onCheckedChange = { onEvent(SettingsEvent.ChapterShortcutsChanged(it)) },
        marks = marks,
    )
}
