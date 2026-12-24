package eu.kanade.tachiyomi.feature.more.state

/** What the About screen's "Check for updates" row says: every check the user asks for ends in one of these. */
enum class UpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    FAILED,
    RATE_LIMITED,
}
