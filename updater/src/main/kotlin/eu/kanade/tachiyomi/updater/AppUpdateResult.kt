package eu.kanade.tachiyomi.updater

/** What a check for an app update found. */
sealed interface AppUpdateResult {
    /**
     * A newer build: [apkUrl] is the file for this device and [checksumsUrl] the release's `SHA256SUMS`, if it has
     * one, to verify it with. [profileUrl] is what Android compiles the APK by as it installs, if the release has it.
     */
    data class NewUpdate(
        val release: GithubRelease,
        val apkUrl: String,
        val checksumsUrl: String?,
        val profileUrl: String? = null,
    ) : AppUpdateResult

    /** Nothing newer, or no release with a file to install. */
    data object NoNewUpdate : AppUpdateResult
}
