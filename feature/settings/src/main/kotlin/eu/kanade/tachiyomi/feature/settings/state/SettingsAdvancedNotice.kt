package eu.kanade.tachiyomi.feature.settings.state

/** A one-shot message of the Advanced page, shown as a snackbar. */
enum class SettingsAdvancedNotice {
    /** OkHttp takes the DoH resolver when the client is built, so J2K asks for a restart. */
    RESTART_REQUIRED,

    /** The user agent had a character OkHttp refuses in a header; the old value stays. */
    USER_AGENT_INVALID,

    /** The crash log file could not be written, J2K's "Failed to get logs". */
    LOGS_FAILED,

    COOKIES_CLEARED,

    COVERS_CLEARED,
}
