package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel

@Suppress("LongParameterList") // Section, state and navigation/import callbacks are stable Compose parameters.
@Composable
fun SettingsScreen(
    section: SettingsSection,
    viewModel: SettingsViewModel,
    onSectionSelect: (SettingsSection) -> Unit,
    onImportLegacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (section) {
        SettingsSection.MAIN -> {
            SettingsMainContent(
                onSectionSelect = onSectionSelect,
                onBack = onBack,
                modifier = modifier,
            )
        }

        SettingsSection.GENERAL -> {
            SettingsGeneralContent(
                state = state,
                onEvent = viewModel::onEvent,
                onBack = onBack,
                modifier = modifier,
            )
        }

        SettingsSection.APPEARANCE -> {
            SettingsAppearanceContent(
                state = state,
                onEvent = viewModel::onEvent,
                onBack = onBack,
                modifier = modifier,
            )
        }

        SettingsSection.ADVANCED -> {
            SettingsAdvancedContent(
                onImportLegacy = onImportLegacy,
                onBack = onBack,
                modifier = modifier,
            )
        }
    }
}
