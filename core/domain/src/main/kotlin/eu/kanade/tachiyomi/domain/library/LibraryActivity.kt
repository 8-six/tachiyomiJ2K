package eu.kanade.tachiyomi.domain.library

data class LibraryActivity(
    val dateAdded: Long = 0L,
    val lastUpdatedAt: Long? = null,
    val lastReadAt: Long? = null,
    val lastFetchedAt: Long? = null,
    val downloadedChapters: Int = 0,
    val tracking: LibraryTracking = LibraryTracking(),
)
