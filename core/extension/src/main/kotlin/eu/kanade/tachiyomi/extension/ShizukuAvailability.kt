package eu.kanade.tachiyomi.extension

enum class ShizukuAvailability {
    /** Neither the Shizuku app nor Sui is on the device. */
    NOT_INSTALLED,

    /** Shizuku is installed but its service does not answer. */
    NOT_RUNNING,

    /** Shizuku runs, but this app may not use it yet. */
    PERMISSION_NEEDED,

    READY,
}
