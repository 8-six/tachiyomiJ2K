package eu.kanade.tachiyomi.updater

/** Which releases an install follows: J2K's `check_for_nightly` and `check_for_betas`. */
enum class AppUpdateChannel {
    /** The latest release only. */
    STABLE,

    /** The newest of the last releases, betas included. */
    BETA,

    /** The rolling `nightly` release. */
    NIGHTLY,
}
