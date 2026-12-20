package eu.kanade.tachiyomi.feature.more.state

/** What the About screen shows of this build; the app fills it from its BuildConfig. */
data class AboutInfo(
    val versionName: String,
    val buildType: String,
    val buildTime: String? = null,
    /** The commit the build came from; empty for a local build. */
    val commitSha: String = "",
) {
    /** The commit as J2K's About shows it, seven characters, so two builds of one version can be told apart. */
    val shortCommit: String?
        get() = commitSha.trim().take(SHORT_COMMIT_LENGTH).ifEmpty { null }

    private companion object {
        const val SHORT_COMMIT_LENGTH = 7
    }
}

/**
 * What the About version row copies, in English as J2K's debug info goes to developers: the build facts, with the
 * full commit when the build has one and the build time when the build recorded it.
 */
fun AboutInfo.clipboardText(): String =
    buildString {
        appendLine("Version: $versionName ($buildType)")

        commitSha.trim().takeIf { commit -> commit.isNotEmpty() }?.let { commit -> appendLine("Commit: $commit") }
        buildTime?.let { time -> appendLine("Build time: $time") }
    }.trimEnd()
