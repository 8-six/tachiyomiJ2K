package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

@Composable
internal fun SuggestionsSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.suggestions)
    SettingsBrowseChoice.entries.forEach { choice ->
        SuggestionChoiceRow(choice = choice, state = state, onEvent = onEvent, marks = marks)
    }

    BrowseToggleRow(
        toggle = SettingsBrowseToggle.SHOW_RELATED_MANGA,
        state = state,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.manga_suggestions_info)
}

@Composable
private fun SuggestionChoiceRow(
    choice: SettingsBrowseChoice,
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = choice.item,
        choice = state.suggestionChoice(choice = choice, resources = LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.BrowseChoiceChanged(choice, index)) },
        marks = marks,
    )
}
