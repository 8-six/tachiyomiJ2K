package eu.kanade.tachiyomi.feature.library.state

/** How many chapters of each work a download takes, oldest first. */
enum class LibraryDownloadAmount {
    NEXT,
    NEXT_FIVE,
    UNREAD,
    ALL,
}
