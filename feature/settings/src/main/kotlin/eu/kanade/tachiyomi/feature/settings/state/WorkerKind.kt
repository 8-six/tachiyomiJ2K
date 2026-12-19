package eu.kanade.tachiyomi.feature.settings.state

/** The app's background jobs, so the list names them instead of showing class names only. */
enum class WorkerKind {
    LIBRARY_UPDATE,
    EXTENSION_UPDATES,
    BACKUP,
    APP_UPDATE_CHECK,
    APP_UPDATE_DOWNLOAD,
    DOWNLOADS,
    TRACKING,

    /** A work no known job owns, such as one left by an older version. */
    OTHER,
}
