package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.DATE_FORMAT_PATTERNS
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

@Composable
internal fun LanguageAndDateSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.language_and_date)
    LanguageRow(state = state, onEvent = onEvent, marks = marks)

    if (state.isBelowAndroid13) {
        SettingsInfoText(textRes = R.string.language_requires_app_restart)
    }

    DateFormatRow(state = state, onEvent = onEvent, marks = marks)
}

@Composable
private fun LanguageRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val languages = AppLanguage.entries

    SettingsChoiceRow(
        item = SettingsItems.appLanguage,
        choice = state.languageChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.AppLanguageChanged(languages[index])) },
        marks = marks,
    )
}

@Composable
private fun DateFormatRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = SettingsItems.dateFormat,
        choice = state.dateFormatChoice(LocalResources.current),
        onSelect = { index -> onEvent(SettingsEvent.DateFormatChanged(DATE_FORMAT_PATTERNS[index])) },
        marks = marks,
    )
}
