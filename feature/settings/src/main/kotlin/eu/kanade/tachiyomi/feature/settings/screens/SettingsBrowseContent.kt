package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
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
import eu.kanade.tachiyomi.feature.settings.state.AUTO_UPDATE_EXTENSIONS_WIFI
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PACKAGE_INSTALLER
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_PRIVATE
import eu.kanade.tachiyomi.feature.settings.state.EXTENSION_INSTALLER_SHIZUKU
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsBrowseToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsMigrationSourcesUndo
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.isSkipPreMigrationVisible

const val SETTINGS_SHIZUKU_DIALOG_TAG = "settings_shizuku_dialog"
const val SETTINGS_REVOKE_TRUST_DIALOG_TAG = "settings_revoke_trust_dialog"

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
    val snackbars = remember { SnackbarHostState() }

    MigrationSourcesUndoEffect(undo = state.browse.migrationSourcesUndo, snackbars = snackbars, onEvent = onEvent)

    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.browse, onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            BrowseToggleRow(
                toggle = SettingsBrowseToggle.HIDE_IN_LIBRARY,
                state = state,
                onEvent = onEvent,
                marks = marks,
            )
            BrowseToggleRow(
                toggle = SettingsBrowseToggle.SHOW_DUPLICATES,
                state = state,
                onEvent = onEvent,
                marks = marks,
            )
            ExtensionsSection(state = state, onEvent = onEvent, marks = marks)
            SearchSection(state = state, onEvent = onEvent, marks = marks)
            SuggestionsSection(state = state, onEvent = onEvent, marks = marks)
            SearchHistorySection(state = state, onEvent = onEvent, marks = marks)
            MigrationSection(state = state, onEvent = onEvent, marks = marks)
            SettingsCategory(titleRes = R.string.nsfw_sources)
            BrowseToggleRow(toggle = SettingsBrowseToggle.SHOW_NSFW, state = state, onEvent = onEvent, marks = marks)
            SettingsInfoText(textRes = R.string.does_not_prevent_unofficial_nsfw)
        }
    }

    if (state.isShizukuDialogVisible) {
        ShizukuMissingDialog(onDismiss = { onEvent(SettingsEvent.ShizukuDialogDismissed) })
    }

    if (state.isRevokeTrustDialogVisible) {
        RevokeTrustDialog(onEvent = onEvent)
    }
}

@Composable
private fun ExtensionsSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.settings_extensions)
    BrowseToggleRow(
        toggle = SettingsBrowseToggle.CHECK_EXTENSION_UPDATES,
        state = state,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsBrowseItems.extensionRepos,
        onClick = { onEvent(SettingsEvent.ExtensionReposRequested) },
        marks = marks,
        summary =
            state.extensionStoreCount
                .takeIf { count -> count > 0 }
                ?.let { count -> pluralStringResource(R.plurals.extension_store_count, count, count) },
    )

    // J2K offers automatic updates only while it checks for them and the installer can update without a prompt.
    if (state.browse.isOn(SettingsBrowseToggle.CHECK_EXTENSION_UPDATES) && state.isAutoUpdateAvailable) {
        SettingsChoiceRow(
            item = SettingsBrowseItems.autoUpdateExtensions,
            choice =
                SettingsChoice(
                    options =
                        listOf(
                            stringResource(R.string.over_any_network),
                            stringResource(R.string.over_wifi_only),
                            stringResource(R.string.dont_auto_update),
                        ),
                    selectedIndex = state.browse.autoUpdateExtensions.coerceIn(minimumValue = 0, maximumValue = 2),
                    defaultIndex = AUTO_UPDATE_EXTENSIONS_WIFI,
                ),
            onSelect = { index -> onEvent(SettingsEvent.AutoUpdateExtensionsChanged(index)) },
            marks = marks,
        )

        // Only Shizuku updates an extension that another installer put on the device, as J2K notes.
        if (state.extensionInstaller != EXTENSION_INSTALLER_SHIZUKU) {
            SettingsInfoText(textRes = R.string.some_extensions_may_not_update)
        }
    }

    InstallerRow(state = state, onEvent = onEvent, marks = marks)

    if (state.isSilentInstallNoteVisible) {
        SettingsInfoText(textRes = R.string.ext_installer_summary)
    }

    SettingsActionRow(
        item = SettingsBrowseItems.revokeTrust,
        onClick = { onEvent(SettingsEvent.RevokeTrustRequested) },
        marks = marks,
    )
}

@Composable
private fun SearchSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.label_global_search)
    // J2K's two-button row over a switch: pinned sources only, or every enabled source.
    SettingsChoiceRow(
        item = SettingsBrowseItems.onlySearchPinned,
        choice =
            SettingsChoice(
                options = listOf(stringResource(R.string.all_enabled), stringResource(R.string.pinned_only)),
                selectedIndex = if (state.browse.isOn(SettingsBrowseToggle.ONLY_SEARCH_PINNED)) 1 else 0,
                defaultIndex = 0,
            ),
        onSelect = { index ->
            onEvent(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.ONLY_SEARCH_PINNED, index == 1))
        },
        marks = marks,
    )
}

@Composable
private fun SearchHistorySection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.search_history)
    BrowseToggleRow(toggle = SettingsBrowseToggle.SHOW_SEARCH_HISTORY, state = state, onEvent = onEvent, marks = marks)

    if (state.browse.hasSearchHistory) {
        SettingsActionRow(
            item = SettingsBrowseItems.clearSearchHistory,
            onClick = { onEvent(SettingsEvent.SearchHistoryCleared) },
            marks = marks,
        )
    }
}

@Composable
private fun MigrationSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.migration)
    SettingsActionRow(
        item = SettingsBrowseItems.sourceMigration,
        onClick = { onEvent(SettingsEvent.SourceMigrationRequested) },
        marks = marks,
    )

    if (state.browse.isSkipPreMigrationVisible) {
        BrowseToggleRow(
            toggle = SettingsBrowseToggle.SKIP_PRE_MIGRATION,
            state = state,
            onEvent = onEvent,
            marks = marks,
        )
    }

    SettingsActionRow(
        item = SettingsBrowseItems.matchPinnedSources,
        onClick = { onEvent(SettingsEvent.MatchPinnedSourcesRequested) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsBrowseItems.matchEnabledSources,
        onClick = { onEvent(SettingsEvent.MatchEnabledSourcesRequested) },
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.you_can_migrate_in_library)
}

@Composable
private fun MigrationSourcesUndoEffect(
    undo: SettingsMigrationSourcesUndo?,
    snackbars: SnackbarHostState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(undo?.id) {
        undo?.let { pending ->
            val result =
                snackbars.showSnackbar(
                    message = resources.getString(R.string.migration_sources_changed),
                    actionLabel = resources.getString(R.string.undo),
                    duration = SnackbarDuration.Long,
                )

            if (result == SnackbarResult.ActionPerformed) {
                currentOnEvent(SettingsEvent.MigrationSourcesUndo(pending.id, pending.previous))
            } else {
                currentOnEvent(SettingsEvent.MigrationSourcesNoticeDismissed(pending.id))
            }
        }
    }
}

@Composable
internal fun BrowseToggleRow(
    toggle: SettingsBrowseToggle,
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = toggle.item,
        checked = state.browse.isOn(toggle),
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.BrowseToggleChanged(toggle, isEnabled)) },
        marks = marks,
    )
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

// J2K revokes at once and toasts that a restart is needed; a confirmation first keeps a stray tap harmless.
@Composable
private fun RevokeTrustDialog(onEvent: (SettingsEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(SettingsEvent.RevokeTrustDismissed) },
        title = { Text(text = stringResource(R.string.ext_revoke_trust)) },
        text = { Text(text = stringResource(R.string.ext_revoke_trust_confirm)) },
        confirmButton = {
            TextButton(onClick = { onEvent(SettingsEvent.RevokeTrustConfirmed) }) {
                Text(text = stringResource(R.string.revoke))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SettingsEvent.RevokeTrustDismissed) }) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
        modifier = Modifier.testTag(SETTINGS_REVOKE_TRUST_DIALOG_TAG),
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
