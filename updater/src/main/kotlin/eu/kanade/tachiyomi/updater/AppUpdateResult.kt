package eu.kanade.tachiyomi.updater

/** What a check for an app update found. */
sealed interface AppUpdateResult {
    /**
     * A newer build: [apkUrl] is the file for this device and [checksumsUrl] the release's `SHA256SUMS`, if it has
     * one, to verify it with.
     */
    data class NewUpdate(
        val release: GithubRelease,
        val apkUrl: String,
        val checksumsUrl: String?,
    ) : AppUpdateResult

    /** Nothing newer, or no release with a file to install. */
    data object NoNewUpdate : AppUpdateResult
}
