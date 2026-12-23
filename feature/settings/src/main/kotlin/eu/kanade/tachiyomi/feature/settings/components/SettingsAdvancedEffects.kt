package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.CHAPTER_CACHE_CLEAR_FAILED
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedNotice
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** The one-shot results of the actions [SettingsAdvancedEvent] runs, each shown once as a snackbar or share sheet. */
@Composable
internal fun SettingsAdvancedResultEffects(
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
                    SettingsAdvancedNotice.FINDING_DOWNLOADS -> R.string.finding_downloads
                    SettingsAdvancedNotice.DOWNLOADS_UNREADABLE -> R.string.downloads_unreadable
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

    DownloadsFoundEffect(found = state.foundDownloads, snackbars = snackbars, onEvent = onEvent)
    ChapterCacheResultEffect(clearedFiles = state.clearedCacheFiles, snackbars = snackbars, onEvent = onEvent)
    DebugLogShareEffect(sharedLog = state.sharedLog, onEvent = onEvent)
}

// Says once how many downloads the refresh found, in place of the "Finding downloads" that started it.
@Composable
private fun DownloadsFoundEffect(
    found: Int?,
    snackbars: SnackbarHostState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(found) {
        found?.let { chapters ->
            snackbars.currentSnackbarData?.dismiss()
            currentOnEvent(SettingsAdvancedEvent.DownloadsFoundShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(
                    resources.getQuantityString(R.plurals.downloads_found, chapters, chapters),
                )
            }
        }
    }
}

// Shows J2K's "Cache cleared" count, or its error, once.
@Composable
private fun ChapterCacheResultEffect(
    clearedFiles: Int?,
    snackbars: SnackbarHostState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
) {
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(clearedFiles) {
        clearedFiles?.let { files ->
            val message =
                if (files == CHAPTER_CACHE_CLEAR_FAILED) {
                    resources.getString(R.string.cache_delete_error)
                } else {
                    resources.getQuantityString(R.plurals.cache_cleared, files, files)
                }

            currentOnEvent(SettingsAdvancedEvent.ChapterCacheResultShown)
            withContext(NonCancellable) {
                snackbars.showSnackbar(message)
            }
        }
    }
}
