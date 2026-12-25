package eu.kanade.tachiyomi.feature.settings.screens

import android.text.format.Formatter
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsActionRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsAdvancedResultEffects
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsCleanupDownloadRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsStorageItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState

/**
 * Settings > Storage: the folder downloads go to and what they use, then the cleanups of downloads and caches.
 * [advanced] holds the size of the chapter cache and the results of the cleanups.
 */
@Suppress("LongParameterList") // The folder comes from the shared settings, the cleanups from the Advanced view model.
@Composable
fun SettingsStorageContent(
    state: SettingsUiState,
    advanced: SettingsAdvancedUiState,
    onEvent: (SettingsEvent) -> Unit,
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val snackbars = remember { SnackbarHostState() }

    // The storage page can delete downloads or move the folder while this page is away.
    LifecycleResumeEffect(onEvent) {
        onEvent(SettingsEvent.DownloadUsageRequested)

        onPauseOrDispose {}
    }

    SettingsAdvancedResultEffects(state = advanced, snackbars = snackbars, onEvent = onAdvancedEvent)

    SettingsScaffold(
        titleRes = R.string.storage,
        onBack = onBack,
        modifier = modifier,
        snackbarHost = { TachiSnackbarHost(snackbars) },
    ) { padding ->
        TachiCardGroups(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
        ) {
            DownloadRows(
                downloads = state.downloads,
                onEvent = onEvent,
                onAdvancedEvent = onAdvancedEvent,
                marks = marks,
            )
            CacheRows(chapterCacheBytes = advanced.chapterCacheBytes, onAdvancedEvent = onAdvancedEvent, marks = marks)
        }
    }
}

@Composable
private fun DownloadRows(
    downloads: SettingsDownloadState,
    onEvent: (SettingsEvent) -> Unit,
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.downloads)
    SettingsActionRow(
        item = SettingsStorageItems.downloadLocation,
        onClick = { onEvent(SettingsEvent.DownloadLocationRequested) },
        marks = marks,
        summary = downloads.location.ifEmpty { stringResource(R.string.download_location_app) },
    )
    SettingsActionRow(
        item = SettingsStorageItems.storageUsage,
        onClick = { onEvent(SettingsEvent.StorageUsageRequested) },
        marks = marks,
        summary = storageUsageSummary(downloads.usedBytes),
    )
    SettingsActionRow(
        item = SettingsStorageItems.refreshDownloads,
        onClick = { onAdvancedEvent(SettingsAdvancedEvent.RefreshDownloadsRequested) },
        marks = marks,
    )
    SettingsCleanupDownloadRow(onEvent = onAdvancedEvent, marks = marks)
}

@Composable
private fun CacheRows(
    chapterCacheBytes: Long?,
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit,
    marks: SettingsMarks,
) {
    val context = LocalContext.current

    SettingsCategory(titleRes = R.string.caches)
    SettingsActionRow(
        item = SettingsStorageItems.clearChapterCache,
        onClick = { onAdvancedEvent(SettingsAdvancedEvent.ClearChapterCacheRequested) },
        marks = marks,
        summary =
            chapterCacheBytes?.let { bytes ->
                stringResource(R.string.used_, Formatter.formatFileSize(context, bytes))
            },
    )
    SettingsActionRow(
        item = SettingsStorageItems.clearCoverCache,
        onClick = { onAdvancedEvent(SettingsAdvancedEvent.ClearCoverCacheRequested) },
        marks = marks,
    )
}

// J2K's summary until the folder is sized, then the total the storage page shows.
@Composable
@ReadOnlyComposable
private fun storageUsageSummary(usedBytes: Long?): String =
    if (usedBytes == null) {
        stringResource(R.string.storage_usage_summary)
    } else {
        stringResource(R.string.storage_usage_total, Formatter.formatShortFileSize(LocalContext.current, usedBytes))
    }

@Preview
@Composable
private fun SettingsStoragePreview() {
    TachiTheme(dynamicColor = false) {
        SettingsStorageContent(
            state =
                SettingsUiState(
                    downloads = SettingsDownloadState(location = "Tachi/downloads", usedBytes = 734_003_200L),
                ),
            advanced = SettingsAdvancedUiState(chapterCacheBytes = 12_582_912L),
            onEvent = {},
            onAdvancedEvent = {},
            onBack = {},
        )
    }
}
