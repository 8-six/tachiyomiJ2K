package eu.kanade.tachiyomi.ui.updater

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.data.updater.AppDownloadState
import eu.kanade.tachiyomi.updater.AppUpdateResult
import eu.kanade.tachiyomi.updater.GithubRelease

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
        private const val DATE_LENGTH = 10
        private const val COMMIT_LENGTH = 7

        // The rolling nightly's tag is always the same word: its day and commit tell the builds apart.
        private fun readableVersion(release: GithubRelease): String {
            if (!release.isNightly) return release.version

            val day = release.publishedAt?.take(DATE_LENGTH)
            val commit = release.nightlyCommit?.take(COMMIT_LENGTH)

            return listOfNotNull(day, commit).joinToString(" · ").ifEmpty { release.version }
        }

        fun fromUpdate(
            update: AppUpdateResult.NewUpdate?,
            download: AppDownloadState,
        ): AppUpdateDialogState? =
            update?.let { found ->
                AppUpdateDialogState(
                    version = readableVersion(found.release),
                    notes = found.release.info.trim(),
                    isNightly = found.release.isNightly,
                    isBeta = found.release.isPreRelease,
                    download = download,
                )
            }
    }
}
