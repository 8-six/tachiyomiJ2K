package eu.kanade.tachiyomi

import android.app.Application
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

// 8SIX -->

/**
 * Values that change on every build. They live in generated resources instead of `BuildConfig` so that a new commit
 * does not invalidate the Kotlin compilation cache of the whole app.
 */
object BuildInfo {
    private val app: Application get() = Injekt.get()

    val commitCount: String get() = app.getString(R.string.build_commit_count)
    val betaCount: String get() = app.getString(R.string.build_beta_count)
    val commitSha: String get() = app.getString(R.string.build_commit_sha)
    val buildTime: String get() = app.getString(R.string.build_time)

    /** Whether this is a nightly build: it keeps the last release's version name, so tell it by this. */
    val isNightly: Boolean get() = app.getString(R.string.build_channel) == "nightly"

    /** How to name this build to people: "Nightly <commit>" for nightlies, the version otherwise. */
    val displayVersion: String
        get() = if (isNightly) "Nightly $commitSha" else BuildConfig.VERSION_NAME
}
// 8SIX <--
