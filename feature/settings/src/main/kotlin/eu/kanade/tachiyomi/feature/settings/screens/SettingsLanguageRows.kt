package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.DATE_FORMAT_PATTERNS
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.formatDateSample

private val DEFAULTS = SettingsUiState()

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
    val options =
        languages.map { language ->
            when (language) {
                AppLanguage.SYSTEM -> stringResource(R.string.system_default)
                AppLanguage.ENGLISH -> stringResource(R.string.language_english)
                AppLanguage.PORTUGUESE_BRAZIL -> stringResource(R.string.language_portuguese_brazil)
            }
        }

    SettingsChoiceRow(
        item = SettingsItems.appLanguage,
        choice =
            SettingsChoice(
                options = options,
                selectedIndex = languages.indexOf(state.appLanguage),
                defaultIndex = languages.indexOf(DEFAULTS.appLanguage),
            ),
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
    val locale = LocalConfiguration.current.locales[0]
    val systemDefault = stringResource(R.string.system_default)
    val options =
        DATE_FORMAT_PATTERNS.map { pattern ->
            stringResource(
                R.string.date_format_option,
                pattern.ifEmpty { systemDefault },
                formatDateSample(pattern = pattern, millis = state.dateSampleMillis, locale = locale),
            )
        }

    SettingsChoiceRow(
        item = SettingsItems.dateFormat,
        choice =
            SettingsChoice(
                options = options,
                selectedIndex = DATE_FORMAT_PATTERNS.indexOf(state.dateFormat).coerceAtLeast(0),
                defaultIndex = DATE_FORMAT_PATTERNS.indexOf(DEFAULTS.dateFormat),
            ),
        onSelect = { index -> onEvent(SettingsEvent.DateFormatChanged(DATE_FORMAT_PATTERNS[index])) },
        marks = marks,
    )
}
