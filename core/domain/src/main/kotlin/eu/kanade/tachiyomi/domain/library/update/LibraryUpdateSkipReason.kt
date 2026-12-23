package eu.kanade.tachiyomi.domain.library.update

/** J2K's reasons for leaving a work out of a library update. */
enum class LibraryUpdateSkipReason {
    COMPLETED,
    HAS_UNREAD,
    NOT_STARTED,
    NOT_ALWAYS_UPDATED,
}
