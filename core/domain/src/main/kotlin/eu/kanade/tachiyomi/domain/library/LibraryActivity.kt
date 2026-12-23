package eu.kanade.tachiyomi.domain.library

data class LibraryActivity(
    val dateAdded: Long = 0L,
    val lastUpdatedAt: Long? = null,
    val lastReadAt: Long? = null,
    /** When the first chapter was read; null until one is marked read. */
    val firstReadAt: Long? = null,
    val lastFetchedAt: Long? = null,
    val downloadedChapters: Int = 0,
    val tracking: LibraryTracking = LibraryTracking(),
)
