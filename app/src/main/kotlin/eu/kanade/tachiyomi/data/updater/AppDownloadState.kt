package eu.kanade.tachiyomi.data.updater

import java.io.File

/** Where the download of the update the dialog shows stands. */
sealed interface AppDownloadState {
    data object Idle : AppDownloadState

    data class Running(
        val percent: Int,
    ) : AppDownloadState

    /** Downloaded and verified; the installer may still need the user to confirm. */
    data class Ready(
        val apk: File,
    ) : AppDownloadState

    data object Failed : AppDownloadState
}
