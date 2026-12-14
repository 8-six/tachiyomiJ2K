package eu.kanade.tachiyomi.extension

import java.io.File

sealed interface InstallerDownloadEvent {
    data class Progress(
        val downloadedBytes: Long,
        val totalBytes: Long?,
    ) : InstallerDownloadEvent

    /** The last event of a download that worked. [file] is in the download directory. */
    data class Done(
        val file: File,
    ) : InstallerDownloadEvent

    /** The last event of a download that failed. No file is left behind. */
    data class Failed(
        val reason: InstallFailure,
    ) : InstallerDownloadEvent
}
