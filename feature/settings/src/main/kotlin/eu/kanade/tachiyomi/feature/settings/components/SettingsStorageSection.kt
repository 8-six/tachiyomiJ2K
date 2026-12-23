package eu.kanade.tachiyomi.feature.settings.components

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsDownloadState
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent

/** The folder downloads go to and what they use, then the cleanups of downloads and caches. */
@Suppress("LongParameterList") // The folder comes from the shared settings, the cleanups from the Advanced view model.
@Composable
internal fun SettingsStorageSection(
    downloads: SettingsDownloadState,
    chapterCacheBytes: Long?,
    onEvent: (SettingsEvent) -> Unit,
    onAdvancedEvent: (SettingsAdvancedEvent) -> Unit,
    marks: SettingsMarks,
) {
    val context = LocalContext.current

    // The storage page can delete downloads or move the folder while this page is away.
    LifecycleResumeEffect(onEvent) {
        onEvent(SettingsEvent.DownloadUsageRequested)

        onPauseOrDispose {}
    }

    SettingsCategory(titleRes = R.string.storage)
    SettingsActionRow(
        item = SettingsBackupItems.downloadLocation,
        onClick = { onEvent(SettingsEvent.DownloadLocationRequested) },
        marks = marks,
        summary = downloads.location,
    )
    SettingsActionRow(
        item = SettingsBackupItems.storageUsage,
        onClick = { onEvent(SettingsEvent.StorageUsageRequested) },
        marks = marks,
        summary = storageUsageSummary(downloads.usedBytes),
    )
    SettingsActionRow(
        item = SettingsBackupItems.refreshDownloads,
        onClick = { onAdvancedEvent(SettingsAdvancedEvent.RefreshDownloadsRequested) },
        marks = marks,
    )
    SettingsCleanupDownloadRow(onEvent = onAdvancedEvent, marks = marks)
    SettingsActionRow(
        item = SettingsBackupItems.clearChapterCache,
        onClick = { onAdvancedEvent(SettingsAdvancedEvent.ClearChapterCacheRequested) },
        marks = marks,
        summary =
            chapterCacheBytes?.let { bytes ->
                stringResource(R.string.used_, Formatter.formatFileSize(context, bytes))
            },
    )
    SettingsActionRow(
        item = SettingsBackupItems.clearCoverCache,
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
