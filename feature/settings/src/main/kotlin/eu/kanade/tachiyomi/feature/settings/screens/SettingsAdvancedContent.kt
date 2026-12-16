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
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar

@Composable
fun SettingsAdvancedContent(
    onImportLegacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings_advanced, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsSectionRow(
                titleRes = R.string.settings_import_legacy,
                summaryRes = R.string.settings_import_legacy_summary,
                onClick = onImportLegacy,
            )
        }
    }
}

@Preview
@Composable
private fun SettingsAdvancedPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsAdvancedContent(onImportLegacy = {}, onBack = {})
    }
}
