package eu.kanade.tachiyomi.feature.manga.state

/** J2K's toolbar download, remove downloads and mark all entries: each acts on many chapters at once. */
enum class EntryMassAction {
    /** The next unread chapter that is not downloaded yet, in reading order. */
    DOWNLOAD_NEXT,
    DOWNLOAD_NEXT_5,
    DOWNLOAD_UNREAD,
    DOWNLOAD_ALL,
    REMOVE_ALL,
    REMOVE_NON_BOOKMARKED,
    REMOVE_READ,
    MARK_ALL_READ,
    MARK_ALL_UNREAD,
    ;

    /** Removing downloads and marking every chapter cannot be undone, so J2K asks first. */
    val isConfirmed: Boolean
        get() = this in CONFIRMED

    private companion object {
        val CONFIRMED = setOf(REMOVE_ALL, REMOVE_NON_BOOKMARKED, REMOVE_READ, MARK_ALL_READ, MARK_ALL_UNREAD)
    }
}
