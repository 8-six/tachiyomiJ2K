package eu.kanade.tachiyomi.feature.settings.screens

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsListItem
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSectionRow
import eu.kanade.tachiyomi.feature.settings.state.DebugInfo
import eu.kanade.tachiyomi.feature.settings.state.DebugInfoUiState

/** J2K's DebugController: Worker info, the backup schema, then the app and device facts a bug report needs. */
@Composable
fun DebugInfoScreen(
    state: DebugInfoUiState,
    onWorkerInfo: () -> Unit,
    onBackupSchema: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        titleRes = R.string.pref_debug_info,
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsSectionRow(
                titleRes = R.string.worker_info,
                summaryRes = R.string.worker_info_summary,
                onClick = onWorkerInfo,
            )
            SettingsSectionRow(
                titleRes = R.string.debug_backup_schema,
                summaryRes = R.string.debug_backup_schema_summary,
                onClick = onBackupSchema,
            )

            state.info?.let { info ->
                // Selectable, so a fact can be pasted into a bug report.
                SelectionContainer {
                    Column {
                        AppInfoRows(info = info)
                        DeviceInfoRows(info = info)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppInfoRows(info: DebugInfo) {
    val context = LocalContext.current
    val unknown = stringResource(R.string.debug_unknown)

    Column {
        SettingsCategory(titleRes = R.string.debug_app_info)
        DebugInfoRow(labelRes = R.string.debug_version, value = "${info.versionName} (${info.buildType})")

        if (info.commitSha.isNotEmpty()) DebugInfoRow(labelRes = R.string.debug_commit, value = info.commitSha)
        info.buildTime?.let { time -> DebugInfoRow(labelRes = R.string.debug_build_time, value = time) }
        DebugInfoRow(labelRes = R.string.debug_webview_version, value = info.webView ?: unknown)
        DebugInfoRow(labelRes = R.string.debug_abis, value = info.abis.joinToString().ifEmpty { unknown })
        DebugInfoRow(
            labelRes = R.string.debug_database_size,
            value = info.databaseBytes?.let { bytes -> Formatter.formatFileSize(context, bytes) } ?: unknown,
        )
    }
}

@Composable
private fun DeviceInfoRows(info: DebugInfo) {
    Column {
        SettingsCategory(titleRes = R.string.debug_device_info)
        DebugInfoRow(labelRes = R.string.debug_model, value = info.model)
        info.oneUiVersion?.let { version ->
            DebugInfoRow(labelRes = R.string.debug_one_ui_version, value = version)
        }

        info.miuiVersion?.let { version ->
            DebugInfoRow(labelRes = R.string.debug_miui_version, value = version)
        }

        DebugInfoRow(labelRes = R.string.debug_android_version, value = info.androidVersion)
    }
}

@Composable
private fun DebugInfoRow(
    @StringRes labelRes: Int,
    value: String,
    modifier: Modifier = Modifier,
) {
    SettingsListItem(
        supportingContent = { Text(text = value) },
        modifier = modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget),
    ) {
        Text(text = stringResource(labelRes))
    }
}

@Preview
@Composable
private fun DebugInfoScreenPreview() {
    TachiTheme(dynamicColor = false) {
        DebugInfoScreen(
            state =
                DebugInfoUiState(
                    info =
                        DebugInfo(
                            versionName = "0.1.0",
                            buildType = "release",
                            webView = "Android System WebView 131.0",
                            abis = listOf("arm64-v8a"),
                            databaseBytes = 1_048_576L,
                            model = "motorola moto g53 5G (cyprus64)",
                            androidVersion = "14 (U1TDS34.94)",
                        ),
                ),
            onWorkerInfo = {},
            onBackupSchema = {},
            onBack = {},
        )
    }
}
