package eu.kanade.tachiyomi.feature.settings.screens

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

private val STARTING_TAB_VALUES = listOf(0, -1, -2, -3)

@Composable
fun SettingsGeneralContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    sdkInt: Int = Build.VERSION.SDK_INT,
) {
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
            StartingTabRow(state = state, onEvent = onEvent)
            SettingsSwitchRow(
                titleRes = R.string.back_to_start,
                summaryRes = R.string.pressing_back_to_start,
                checked = state.isBackToStart,
                onCheckedChange = { onEvent(SettingsEvent.BackToStartChanged(it)) },
            )

            SettingsCategory(titleRes = R.string.locale)
            LanguageRow(state = state, onEvent = onEvent)

            if (sdkInt < Build.VERSION_CODES.TIRAMISU) {
                SettingsInfoText(textRes = R.string.language_requires_app_restart)
            }
        }
    }
}

@Composable
private fun StartingTabRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val options =
        listOf(
            stringResource(R.string.last_used_library_recents),
            stringResource(R.string.library),
            stringResource(R.string.recents),
            stringResource(R.string.browse),
        )
    val selectedIndex = STARTING_TAB_VALUES.indexOf(state.startingTab).takeIf { it >= 0 } ?: 0

    SettingsChoiceRow(
        titleRes = R.string.starting_screen,
        options = options,
        selectedIndex = selectedIndex,
        onSelect = { index ->
            onEvent(SettingsEvent.StartingTabChanged(STARTING_TAB_VALUES[index]))
        },
    )
}

@Composable
private fun LanguageRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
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
        titleRes = R.string.language,
        options = options,
        selectedIndex = languages.indexOf(state.appLanguage),
        onSelect = { index -> onEvent(SettingsEvent.AppLanguageChanged(languages[index])) },
    )
}

@Preview
@Composable
private fun SettingsGeneralPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsGeneralContent(state = SettingsUiState(), onEvent = {}, onBack = {})
    }
}
