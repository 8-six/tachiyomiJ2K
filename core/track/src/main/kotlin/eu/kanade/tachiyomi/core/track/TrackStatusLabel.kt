package eu.kanade.tachiyomi.core.track

/** The label of a tracker status. The UI maps each one to its string resource, as J2K names them. */
enum class TrackStatusLabel {
    READING,
    CURRENTLY_READING,
    PLAN_TO_READ,
    WANT_TO_READ,
    COMPLETED,
    PAUSED,
    ON_HOLD,
    DROPPED,
    REREADING,
    UNREAD,
    CONSIDERING,
    READING_LIST,
    WISH_LIST,
    COMPLETE_LIST,
    UNFINISHED_LIST,
    ON_HOLD_LIST,
}
