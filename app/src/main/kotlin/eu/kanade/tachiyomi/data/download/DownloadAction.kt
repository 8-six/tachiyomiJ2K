package eu.kanade.tachiyomi.data.download

/** The buttons of J2K's download notifications. */
enum class DownloadAction(
    val intentAction: String,
) {
    PAUSE("eu.kanade.tachiyomi.action.PAUSE_DOWNLOADS"),
    RESUME("eu.kanade.tachiyomi.action.RESUME_DOWNLOADS"),
    CANCEL_ALL("eu.kanade.tachiyomi.action.CLEAR_DOWNLOADS"),
}
