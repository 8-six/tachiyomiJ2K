package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedDataRows
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedDebugRows
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedResultEffects
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import kotlinx.coroutines.launch
import android.R as AndroidR
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SETTINGS_CLEAR_WEBVIEW_CONFIRM_TAG = "settings_clear_webview_confirm"

@Suppress("LongParameterList") // State, events, back, the legacy import and a search hit.
@Composable
fun SettingsAdvancedContent(
    onImportLegacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    state: SettingsAdvancedUiState = SettingsAdvancedUiState(),
    onEvent: (SettingsAdvancedEvent) -> Unit = {},
    highlightKey: String? = null,
) {
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val batteryOff = stringResource(R.string.battery_optimization_disabled)

    SettingsAdvancedResultEffects(state = state, snackbars = snackbars, onEvent = onEvent)

    SettingsScaffold(
        titleRes = R.string.settings_advanced,
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        TachiCardGroups(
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
            SettingsAdvancedDebugRows(state = state, onEvent = onEvent, highlightKey = highlightKey)
            BackgroundActivityRows(
                highlightKey = highlightKey,
                onAlreadyOff = { scope.launch { snackbars.showSnackbar(batteryOff) } },
            )
            SettingsCategory(titleRes = R.string.data_management)
            SettingsAdvancedDataRows(onEvent = onEvent, highlightKey = highlightKey)
            SettingsSectionRow(
                titleRes = R.string.clear_webview_data,
                summaryRes = R.string.clear_webview_data_summary,
                onClick = { onEvent(SettingsAdvancedEvent.ClearWebViewRequested) },
            )
            SettingsAdvancedNetworkRows(state = state, onEvent = onEvent, highlightKey = highlightKey)
        }
    }

    if (state.isClearWebViewConfirmVisible) {
        ClearWebViewDialog(onEvent = onEvent)
    }
}

// J2K's Background activity category; both rows leave the app, so they hold no value.
@Composable
private fun BackgroundActivityRows(
    highlightKey: String?,
    onAlreadyOff: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = rememberLinkHandler()
    val marks = remember(highlightKey) { SettingsMarks(highlightKey = highlightKey) }

    SettingsCategory(titleRes = R.string.label_background_activity)
    SettingsActionRow(
        item = SettingsAdvancedItems.disableBatteryOptimization,
        onClick = { if (!context.openBatterySettings()) onAlreadyOff() },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.dontKillMyApp,
        onClick = { uriHandler.openUri(DONT_KILL_MY_APP_URL) },
        marks = marks,
    )
}

@Composable
private fun ClearWebViewDialog(onEvent: (SettingsAdvancedEvent) -> Unit) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(SettingsAdvancedEvent.ClearWebViewDismissed) },
        title = { Text(text = stringResource(R.string.clear_webview_data)) },
        text = { Text(text = stringResource(R.string.clear_webview_data_confirm)) },
        confirmButton = {
            TachiDestructiveButton(
                onClick = { onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SETTINGS_CLEAR_WEBVIEW_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_clear))
            }
        },
        dismissButton = {
            TachiTextButton(
                onClick = { onEvent(SettingsAdvancedEvent.ClearWebViewDismissed) },
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(text = stringResource(AndroidR.string.cancel))
            }
        },
    )
}

@Preview
@Composable
private fun SettingsAdvancedPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsAdvancedContent(onImportLegacy = {}, onBack = {})
    }
}
