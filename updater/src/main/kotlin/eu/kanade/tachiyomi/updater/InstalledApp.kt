package eu.kanade.tachiyomi.updater

/** The build that is installed, which an update has to be newer than. */
data class InstalledApp(
    /** `BuildConfig.VERSION_NAME`. */
    val versionName: String,
    /** The commit it was built from, empty when unknown. */
    val commitSha: String = "",
    /** When it was built, like `2026-10-23T12:20Z`, empty when unknown. */
    val buildTime: String = "",
    /** `Build.SUPPORTED_ABIS`, the preferred first. */
    val abis: List<String> = emptyList(),
)
