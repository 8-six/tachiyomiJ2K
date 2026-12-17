package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.DATE_FORMAT_PATTERNS
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.formatDateSample

private val STARTING_TAB_VALUES = listOf(0, -1, -2, -3)
private val DEFAULTS = SettingsUiState()

// Noon UTC on 2026-12-17, so every time zone shows the same day in previews.
private const val PREVIEW_DATE_MILLIS = 1_797_508_800_000L

@Composable
fun SettingsGeneralContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings_general, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            StartingTabRow(state = state, onEvent = onEvent, marks = marks)
            SettingsSwitchRow(
                item = SettingsItems.backToStart,
                checked = state.isBackToStart,
                onCheckedChange = { onEvent(SettingsEvent.BackToStartChanged(it)) },
                marks = marks,
            )
            SettingsActionRow(
                item = SettingsItems.manageNotifications,
                onClick = { onEvent(SettingsEvent.ManageNotifications) },
                marks = marks,
            )

            ShortcutsSection(state = state, onEvent = onEvent, marks = marks)

            SettingsCategory(titleRes = R.string.locale)
            DateFormatRow(state = state, onEvent = onEvent, marks = marks)
            LanguageRow(state = state, onEvent = onEvent, marks = marks)

            if (state.isBelowAndroid13) {
                SettingsInfoText(textRes = R.string.language_requires_app_restart)
            }
        }
    }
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
private fun ShortcutsSection(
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

@Preview
@Composable
private fun SettingsGeneralPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsGeneralContent(
            state =
                SettingsUiState(
                    dateSampleMillis = PREVIEW_DATE_MILLIS,
                    isBackToStart = false,
                    modifiedKeys = setOf(SettingsItems.backToStart.key),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
