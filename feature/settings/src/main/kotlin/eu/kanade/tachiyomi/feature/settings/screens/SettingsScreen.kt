package eu.kanade.tachiyomi.feature.settings.screens

import android.app.KeyguardManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupAction
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntries
import eu.kanade.tachiyomi.feature.settings.state.SettingsSourceCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel

/**
 * One settings page. [onSectionSelect] opens a section, with the key of a search hit to scroll to and flash;
 * that key comes back here as [highlightKey]. The app hands in the tracking page from :feature:tracking and
 * [about] from :feature:more; [onEditCategories] opens the app's Edit categories, [onExtensionRepos] its extension
 * stores, [onFindDuplicates] the library duplicates page, [onLibraryDisplay] its display options, [onMigration] its
 * migration sources page and
 * [onDownloadLocation] its download storage page, which picks the folder and lists the storage usage.
 * The backup page shows [backup], the manual backup and
 * database export that `SettingsBackupViewModel` runs, sends it [onBackupAction] and names new files with
 * [backupFileName] and [databaseFileName]. [about] should show [SettingsAppUpdateSection], where search finds the
 * update rows. [otherSearchEntries] adds the rows of the app's own pages, such as tracking, to the search.
 */
@Suppress("LongParameterList", "LongMethod") // Section, state, navigation, search hit, app pages; one branch each.
@Composable
fun SettingsScreen(
    section: SettingsSection,
    viewModel: SettingsViewModel,
    onSectionSelect: (SettingsSection, String?) -> Unit,
    onImportLegacy: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    onEditCategories: () -> Unit = {},
    onDownloadLocation: () -> Unit = {},
    onExtensionRepos: () -> Unit = {},
    onFindDuplicates: () -> Unit = {},
    onLibraryDisplay: () -> Unit = {},
    onMigration: () -> Unit = {},
    backup: SettingsBackupUiState = SettingsBackupUiState(),
    onBackupAction: (SettingsBackupAction) -> Unit = {},
    backupFileName: () -> String = { "" },
    databaseFileName: () -> String = { "" },
    tracking: @Composable (Modifier) -> Unit = {},
    about: @Composable (Modifier) -> Unit = {},
    advanced: SettingsAdvancedUiState = SettingsAdvancedUiState(),
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit = {},
    onClearDatabase: () -> Unit = {},
    onDebugInfo: () -> Unit = {},
    otherSearchEntries: @Composable () -> SettingsSearchEntries = { SettingsSearchEntries() },
    sourceCategories: SettingsSourceCategories = SettingsSourceCategories(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onEvent =
        rememberSettingsEvents(
            forward = viewModel::onEvent,
            onEditCategories = onEditCategories,
            onDownloadLocation = onDownloadLocation,
            onExtensionRepos = onExtensionRepos,
            onFindDuplicates = onFindDuplicates,
            onLibraryDisplay = onLibraryDisplay,
            onMigration = onMigration,
        )

    when (section) {
        SettingsSection.MAIN -> {
            SettingsMainContent(
                state = state,
                onEvent = onEvent,
                onSectionSelect = onSectionSelect,
                onBack = onBack,
                modifier = modifier,
                advanced = advanced,
                otherEntries = otherSearchEntries,
            )
        }

        SettingsSection.APPEARANCE -> {
            SettingsAppearanceContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.LIBRARY -> {
            SettingsLibraryContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.RECENTS -> {
            SettingsRecentsContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.READER -> {
            SettingsReaderContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.SOURCES -> {
            SettingsSourcesContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
                sourceCategories = sourceCategories,
            )
        }

        SettingsSection.DOWNLOADS -> {
            SettingsDownloadsContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.TRACKING -> {
            tracking(modifier)
        }

        SettingsSection.BACKUP -> {
            SettingsBackupContent(
                state = state,
                backup = backup,
                onEvent = onEvent,
                onAction = onBackupAction,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
                fileName = backupFileName,
                databaseFileName = databaseFileName,
            )
        }

        SettingsSection.STORAGE -> {
            SettingsStorageContent(
                state = state,
                advanced = advanced,
                onEvent = onEvent,
                onAdvancedEvent = onAdvancedEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
            )
        }

        SettingsSection.SECURITY -> {
            val context = LocalContext.current

            SettingsSecurityContent(
                state = state,
                onEvent = onEvent,
                onBack = onBack,
                modifier = modifier,
                highlightKey = highlightKey,
                isAppLockSupported = remember(context) { context.hasScreenLock() },
            )
        }

        SettingsSection.ADVANCED -> {
            SettingsAdvancedContent(
                onImportLegacy = onImportLegacy,
                onBack = onBack,
                modifier = modifier,
                state = advanced,
                highlightKey = highlightKey,
                onEvent = { event ->
                    routeAdvancedEvent(
                        event = event,
                        onAdvancedEvent = onAdvancedEvent,
                        onClearDatabase = onClearDatabase,
                        onDebugInfo = onDebugInfo,
                    )
                },
            )
        }

        SettingsSection.ABOUT -> {
            about(modifier)
        }
    }
}

// The view model takes every event but the ones that leave the settings for another page.
@Suppress("LongParameterList") // Each app page the settings hand off to.
@Composable
private fun rememberSettingsEvents(
    forward: (SettingsEvent) -> Unit,
    onEditCategories: () -> Unit,
    onDownloadLocation: () -> Unit,
    onExtensionRepos: () -> Unit,
    onFindDuplicates: () -> Unit,
    onLibraryDisplay: () -> Unit,
    onMigration: () -> Unit,
): (SettingsEvent) -> Unit {
    val context = LocalContext.current
    val currentForward by rememberUpdatedState(forward)
    val pages by rememberUpdatedState(
        mapOf(
            SettingsEvent.EditCategories to onEditCategories,
            SettingsEvent.DownloadLocationRequested to onDownloadLocation,
            SettingsEvent.StorageUsageRequested to onDownloadLocation,
            SettingsEvent.ExtensionReposRequested to onExtensionRepos,
            SettingsEvent.FindDuplicatesRequested to onFindDuplicates,
            SettingsEvent.LibraryDisplayRequested to onLibraryDisplay,
            SettingsEvent.SourceMigrationRequested to onMigration,
        ),
    )

    return remember(context) {
        { event ->
            val page = pages[event]

            if (event == SettingsEvent.ManageNotifications) {
                context.openNotificationSettings()
            } else if (page != null) {
                page()
            } else {
                currentForward(event)
            }
        }
    }
}

/**
 * J2K offers the app lock only where a biometric or the device credential can unlock it; both need a screen lock,
 * so a device without one cannot lock the app.
 */
internal fun Context.hasScreenLock(): Boolean = getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

/** J2K's "Manage notifications" row: the system page of this app's notification channels. */
internal fun Context.openNotificationSettings() {
    val intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

// Opening Clear database or Debug info is navigation, which the app owns; the rest goes to the ViewModel.
private fun routeAdvancedEvent(
    event: SettingsAdvancedEvent,
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit,
    onClearDatabase: () -> Unit,
    onDebugInfo: () -> Unit,
) {
    if (event == SettingsAdvancedEvent.ClearDatabaseOpened) {
        onClearDatabase()
    } else if (event == SettingsAdvancedEvent.DebugInfoOpened) {
        onDebugInfo()
    } else {
        onAdvancedEvent(event)
    }
}
