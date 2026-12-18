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
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/**
 * J2K's Security and privacy page with the rows Tachi enforces today. App lock and secure screen join it once the
 * app applies them; a row that does nothing would mislead.
 */
@Composable
fun SettingsSecurityContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings_security, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsSwitchRow(
                item = SettingsItems.hideNotificationContent,
                checked = state.isNotificationContentHidden,
                onCheckedChange = { isEnabled -> onEvent(SettingsEvent.HideNotificationContentChanged(isEnabled)) },
                marks = marks,
            )
        }
    }
}

@Preview
@Composable
private fun SettingsSecurityPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsSecurityContent(state = SettingsUiState(), onEvent = {}, onBack = {})
    }
}
