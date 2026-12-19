package eu.kanade.tachiyomi.ui.updater

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.updater.AppUpdateResult

/** What the update dialog shows: the version, its notes and where its download stands. */
@Immutable
data class AppUpdateDialogState(
    val version: String,
    val notes: String,
    val isNightly: Boolean,
    val isBeta: Boolean,
    val download: AppDownloadState = AppDownloadState.Idle,
) {
    companion object {
        fun fromUpdate(
            update: AppUpdateResult.NewUpdate?,
            download: AppDownloadState,
        ): AppUpdateDialogState? =
            update?.let { found ->
                AppUpdateDialogState(
                    version = found.release.version,
                    notes = found.release.info.trim(),
                    isNightly = found.release.isNightly,
                    isBeta = found.release.isPreRelease,
                    download = download,
                )
            }
    }
}
