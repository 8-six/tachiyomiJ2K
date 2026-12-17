package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PACKAGE_INSTALLER
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PRIVATE
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

const val SETTINGS_SHIZUKU_DIALOG_TAG = "settings_shizuku_dialog"

/** J2K's Shizuku download page, which the dialog opens when Shizuku is missing. */
const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download"

private val INSTALLER_VALUES =
    listOf(EXTENSION_INSTALLER_PACKAGE_INSTALLER, EXTENSION_INSTALLER_SHIZUKU, EXTENSION_INSTALLER_PRIVATE)

@Composable
fun SettingsBrowseContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.browse, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            SettingsCategory(titleRes = R.string.settings_extensions)
            InstallerRow(state = state, onEvent = onEvent, marks = marks)

            if (state.isSilentInstallNoteVisible) {
                SettingsInfoText(textRes = R.string.ext_installer_summary)
            }
        }
    }

    if (state.isShizukuDialogVisible) {
        ShizukuMissingDialog(onDismiss = { onEvent(SettingsEvent.ShizukuDialogDismissed) })
    }
}

@Composable
private fun InstallerRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val options =
        listOf(
            stringResource(R.string.ext_installer_default),
            stringResource(R.string.ext_installer_shizuku),
            stringResource(R.string.ext_installer_private),
        )
    val selectedIndex = INSTALLER_VALUES.indexOf(state.extensionInstaller).takeIf { it >= 0 } ?: 0

    SettingsChoiceRow(
        item = SettingsItems.extensionInstaller,
        choice =
            SettingsChoice(
                options = options,
                selectedIndex = selectedIndex,
                defaultIndex = INSTALLER_VALUES.indexOf(SettingsUiState().extensionInstaller).coerceAtLeast(0),
            ),
        onSelect = { index -> onEvent(SettingsEvent.ExtensionInstallerChanged(INSTALLER_VALUES[index])) },
        marks = marks,
    )
}

@Composable
private fun ShizukuMissingDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.ext_installer_shizuku)) },
        text = { Text(text = stringResource(R.string.ext_installer_shizuku_unavailable_dialog)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    uriHandler.openUri(SHIZUKU_DOWNLOAD_URL)
                },
            ) {
                Text(text = stringResource(R.string.ext_installer_shizuku_download))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
        modifier = Modifier.testTag(SETTINGS_SHIZUKU_DIALOG_TAG),
    )
}

@Preview
@Composable
private fun SettingsBrowsePreview() {
    TachiTheme(dynamicColor = false) {
        SettingsBrowseContent(
            state = SettingsUiState(extensionInstaller = EXTENSION_INSTALLER_SHIZUKU, isBelowAndroid12 = true),
            onEvent = {},
            onBack = {},
        )
    }
}
