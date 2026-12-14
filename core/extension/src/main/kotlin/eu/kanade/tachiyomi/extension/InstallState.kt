package eu.kanade.tachiyomi.extension

sealed interface InstallState {
    data object Pending : InstallState

    /** [totalBytes] is null when the server sent no length. */
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long?,
    ) : InstallState

    data object Installing : InstallState

    data object Installed : InstallState

    data class Error(
        val reason: InstallFailure,
    ) : InstallState
}
