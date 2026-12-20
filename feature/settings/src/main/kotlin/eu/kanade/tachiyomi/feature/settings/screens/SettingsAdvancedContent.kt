package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.ChapterCacheResultEffect
import eu.kanade.tachiyomi.feature.settings.components.DebugLogShareEffect
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedDataRows
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedDebugRows
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedNotice
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.R as AndroidR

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

    AdvancedResultEffects(state = state, snackbars = snackbars, onEvent = onEvent)

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings_advanced, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbars) },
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
            SettingsAdvancedDebugRows(state = state, onEvent = onEvent, highlightKey = highlightKey)
            BackgroundActivityRows(
                highlightKey = highlightKey,
                onAlreadyOff = { scope.launch { snackbars.showSnackbar(batteryOff) } },
            )
            SettingsCategory(titleRes = R.string.data_management)
            SettingsAdvancedDataRows(state = state, onEvent = onEvent, highlightKey = highlightKey)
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

// The page's one-shot results, each shown once as a snackbar or the share sheet.
@Composable
private fun AdvancedResultEffects(
    state: SettingsAdvancedUiState,
    snackbars: SnackbarHostState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(state.notice) {
        state.notice?.let { notice ->
            val message =
                when (notice) {
                    SettingsAdvancedNotice.RESTART_REQUIRED -> R.string.requires_app_restart
                    SettingsAdvancedNotice.USER_AGENT_INVALID -> R.string.error_user_agent_string_invalid
                    SettingsAdvancedNotice.LOGS_FAILED -> R.string.failed_to_get_logs
                    SettingsAdvancedNotice.COOKIES_CLEARED -> R.string.cookies_cleared
                    SettingsAdvancedNotice.COVERS_CLEARED -> R.string.cover_cache_cleared
                }

            currentOnEvent(SettingsAdvancedEvent.NoticeShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(resources.getString(message))
            }
        }
    }

    LaunchedEffect(state.isWebViewCleared) {
        state.isWebViewCleared?.let { isCleared ->
            val message = if (isCleared) R.string.webview_data_deleted else R.string.webview_data_delete_failed

            currentOnEvent(SettingsAdvancedEvent.ResultShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(resources.getString(message))
            }
        }
    }

    LaunchedEffect(state.cleanedDownloadFolders) {
        state.cleanedDownloadFolders?.let { folders ->
            val message =
                if (folders == 0) {
                    resources.getString(R.string.no_folders_to_cleanup)
                } else {
                    resources.getQuantityString(R.plurals.cleanup_done, folders, folders)
                }

            currentOnEvent(SettingsAdvancedEvent.DownloadCleanupResultShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(message)
            }
        }
    }

    ChapterCacheResultEffect(clearedFiles = state.clearedCacheFiles, snackbars = snackbars, onEvent = onEvent)
    DebugLogShareEffect(sharedLog = state.sharedLog, onEvent = onEvent)
}

// J2K's Background activity category; both rows leave the app, so they hold no value.
@Composable
private fun BackgroundActivityRows(
    highlightKey: String?,
    onAlreadyOff: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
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
    AlertDialog(
        onDismissRequest = { onEvent(SettingsAdvancedEvent.ClearWebViewDismissed) },
        title = { Text(text = stringResource(R.string.clear_webview_data)) },
        text = { Text(text = stringResource(R.string.clear_webview_data_confirm)) },
        confirmButton = {
            TextButton(
                onClick = { onEvent(SettingsAdvancedEvent.ClearWebViewConfirmed) },
                modifier = Modifier.heightIn(min = 48.dp).testTag(SETTINGS_CLEAR_WEBVIEW_CONFIRM_TAG),
            ) {
                Text(text = stringResource(R.string.clear))
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onEvent(SettingsAdvancedEvent.ClearWebViewDismissed) },
                modifier = Modifier.heightIn(min = 48.dp),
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
