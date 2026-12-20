package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.value

@Immutable
private data class SuggestionOption(
    val item: SettingsItem,
    val choice: SettingsBrowseChoice,
    val labels: List<Int>,
)

private val MANGA_SUGGESTIONS =
    SuggestionOption(
        item = SettingsBrowseItems.showMangaSuggestions,
        choice = SettingsBrowseChoice.MANGA_SUGGESTIONS,
        labels = listOf(R.string.never, R.string.over_wifi_only, R.string.always),
    )

private val MANGA_SUGGESTIONS_SOURCE =
    SuggestionOption(
        item = SettingsBrowseItems.mangaSuggestionsSource,
        choice = SettingsBrowseChoice.MANGA_SUGGESTIONS_SOURCE,
        labels =
            listOf(
                R.string.manga_suggestions_from_source,
                R.string.manga_suggestions_from_trackers,
            ),
    )

private val PRECACHE_COVER_CHOICES =
    SuggestionOption(
        item = SettingsBrowseItems.precacheCoverChoices,
        choice = SettingsBrowseChoice.PRECACHE_COVER_CHOICES,
        labels = listOf(R.string.never, R.string.over_wifi_only, R.string.always),
    )

@Composable
internal fun SuggestionsSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.suggestions)
    SuggestionChoiceRow(spec = MANGA_SUGGESTIONS, state = state, onEvent = onEvent, marks = marks)
    SuggestionChoiceRow(spec = MANGA_SUGGESTIONS_SOURCE, state = state, onEvent = onEvent, marks = marks)
    SuggestionChoiceRow(spec = PRECACHE_COVER_CHOICES, state = state, onEvent = onEvent, marks = marks)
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
    spec: SuggestionOption,
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = spec.item,
        choice =
            SettingsChoice(
                options = spec.labels.map { label -> stringResource(label) },
                selectedIndex =
                    state.browse
                        .value(spec.choice)
                        .coerceIn(minimumValue = 0, maximumValue = spec.labels.lastIndex),
                defaultIndex = spec.choice.default,
            ),
        onSelect = { index -> onEvent(SettingsEvent.BrowseChoiceChanged(spec.choice, index)) },
        marks = marks,
    )
}
