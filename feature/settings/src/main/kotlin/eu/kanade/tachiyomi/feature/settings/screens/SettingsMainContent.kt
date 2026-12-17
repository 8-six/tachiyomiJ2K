package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar

@Composable
fun SettingsMainContent(
    onSectionSelect: (SettingsSection) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsSectionRow(
                titleRes = R.string.settings_general,
                summaryRes = R.string.settings_general_summary,
                onClick = { onSectionSelect(SettingsSection.GENERAL) },
            )
            SettingsSectionRow(
                titleRes = R.string.settings_appearance,
                summaryRes = R.string.settings_appearance_summary,
                onClick = { onSectionSelect(SettingsSection.APPEARANCE) },
            )
            SettingsSectionRow(
                titleRes = R.string.browse,
                summaryRes = R.string.settings_browse_summary,
                onClick = { onSectionSelect(SettingsSection.BROWSE) },
            )
            SettingsSectionRow(
                titleRes = R.string.settings_tracking,
                summaryRes = R.string.settings_tracking_summary,
                onClick = { onSectionSelect(SettingsSection.TRACKING) },
            )
            SettingsSectionRow(
                titleRes = R.string.settings_advanced,
                summaryRes = R.string.settings_advanced_summary,
                onClick = { onSectionSelect(SettingsSection.ADVANCED) },
            )
        }
    }
}

@Preview
@Composable
private fun SettingsMainContentPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsMainContent(onSectionSelect = {}, onBack = {})
    }
}
