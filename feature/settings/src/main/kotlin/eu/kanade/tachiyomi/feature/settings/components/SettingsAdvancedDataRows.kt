package eu.kanade.tachiyomi.feature.settings.components

import android.text.format.Formatter
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.CHAPTER_CACHE_CLEAR_FAILED
import eu.kanade.tachiyomi.feature.settings.state.LibraryRefreshTarget
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** J2K's data rows of Settings > Advanced: the chapter cache, Clear database and the library refreshes. */
@Composable
internal fun SettingsAdvancedDataRows(
    state: SettingsAdvancedUiState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
    highlightKey: String? = null,
) {
    val marks = remember(highlightKey) { SettingsMarks(highlightKey = highlightKey) }
    val context = LocalContext.current
    val cacheSummary =
        state.chapterCacheBytes?.let { bytes ->
            stringResource(R.string.used_, Formatter.formatFileSize(context, bytes))
        }

    SettingsActionRow(
        item = SettingsAdvancedItems.clearChapterCache,
        onClick = { onEvent(SettingsAdvancedEvent.ClearChapterCacheRequested) },
        marks = marks,
        summary = cacheSummary,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.clearCoverCache,
        onClick = { onEvent(SettingsAdvancedEvent.ClearCoverCacheRequested) },
        marks = marks,
    )
    SettingsCleanupDownloadRow(onEvent = onEvent, marks = marks)
    SettingsActionRow(
        item = SettingsAdvancedItems.clearDatabase,
        onClick = { onEvent(SettingsAdvancedEvent.ClearDatabaseOpened) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshCovers,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.COVERS)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshMetadata,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.METADATA)) },
        marks = marks,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.refreshTracking,
        onClick = { onEvent(SettingsAdvancedEvent.LibraryRefreshRequested(LibraryRefreshTarget.TRACKING)) },
        marks = marks,
    )
}

/** Shows J2K's "Cache cleared" count, or its error, once. */
@Composable
internal fun ChapterCacheResultEffect(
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
