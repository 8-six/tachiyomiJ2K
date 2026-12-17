package eu.kanade.tachiyomi.feature.tracking.state

/** How a tracker logs in, as J2K's tracking settings do. */
enum class TrackerLoginKind {
    /** OAuth in the browser, back through the app's redirect address. */
    BROWSER,

    /** J2K's user name and password dialog. */
    CREDENTIALS,

    /** An enhanced tracker, turned on and off without an account. */
    ENHANCED,
}
