package eu.kanade.tachiyomi.feature.downloads.state

/**
 * The downloads folder the user chose. [path] is null for the app's internal folder. The download storage is opened
 * when the app starts, so [isRestartNeeded] is true after a change until the app restarts.
 */
data class DownloadsFolder(
    val path: String? = null,
    val isRestartNeeded: Boolean = false,
)
