package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.value

private val DEFAULTS = SettingsUiState()
private val STARTING_TAB_VALUES = listOf(0, -1, -2, -3)
private val NOVELS_TAB_VALUES = listOf(0, 1, 2)
private val ALIGNMENT_VALUES = listOf(0, 1, 2)
private val NAV_LABEL_VALUES = listOf(0, 1, 2)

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
        choice =
            SettingsChoice(
                options =
                    NOVELS_TAB_VALUES.map { value ->
                        when (value) {
                            PreferenceValues.NOVELS_TAB_ALWAYS -> stringResource(R.string.always)
                            PreferenceValues.NOVELS_TAB_NEVER -> stringResource(R.string.never)
                            else -> stringResource(R.string.automatic)
                        }
                    },
                selectedIndex = NOVELS_TAB_VALUES.indexOf(state.novelsTab).coerceAtLeast(0),
                defaultIndex = NOVELS_TAB_VALUES.indexOf(DEFAULTS.novelsTab),
            ),
        onSelect = { index -> onEvent(SettingsEvent.NovelsTabChanged(NOVELS_TAB_VALUES[index])) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.navLabels,
        choice =
            SettingsChoice(
                options =
                    listOf(
                        stringResource(R.string.always),
                        stringResource(R.string.nav_labels_selected),
                        stringResource(R.string.never),
                    ),
                selectedIndex = NAV_LABEL_VALUES.indexOf(state.navLabels).coerceAtLeast(0),
                defaultIndex = NAV_LABEL_VALUES.indexOf(DEFAULTS.navLabels),
            ),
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
    val options =
        listOf(
            stringResource(R.string.last_used_library_recents),
            stringResource(R.string.library),
            stringResource(R.string.recents),
            stringResource(R.string.browse),
        )

    SettingsChoiceRow(
        item = SettingsItems.startingTab,
        choice =
            SettingsChoice(
                options = options,
                // J2K also stores 1 for "last used", from before Browse could be the start.
                selectedIndex = STARTING_TAB_VALUES.indexOf(state.startingTab).coerceAtLeast(0),
                defaultIndex = STARTING_TAB_VALUES.indexOf(DEFAULTS.startingTab),
            ),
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
        choice =
            SettingsChoice(
                options =
                    sideNavModes.map { mode ->
                        when (mode) {
                            PreferenceValues.SideNavMode.DEFAULT -> stringResource(R.string.default_behavior)
                            PreferenceValues.SideNavMode.NEVER -> stringResource(R.string.never)
                            PreferenceValues.SideNavMode.ALWAYS -> stringResource(R.string.always)
                        }
                    },
                selectedIndex = sideNavModes.indexOf(state.sideNavMode),
                defaultIndex = sideNavModes.indexOf(DEFAULTS.sideNavMode),
            ),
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
        choice =
            SettingsChoice(
                options =
                    ALIGNMENT_VALUES.map { value ->
                        when (value) {
                            0 -> stringResource(R.string.top)
                            1 -> stringResource(R.string.center)
                            else -> stringResource(R.string.bottom)
                        }
                    },
                selectedIndex = ALIGNMENT_VALUES.indexOf(state.sideNavIconAlignment).takeIf { it >= 0 } ?: 1,
                defaultIndex = ALIGNMENT_VALUES.indexOf(DEFAULTS.sideNavIconAlignment),
            ),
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
