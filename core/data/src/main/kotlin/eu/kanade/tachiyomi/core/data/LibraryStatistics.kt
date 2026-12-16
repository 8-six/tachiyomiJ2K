package eu.kanade.tachiyomi.core.data

data class LibraryStatistics(
    val works: Long = 0,
    val libraryWorks: Long = 0,
    val categories: Long = 0,
    val chapters: Long = 0,
    val readChapters: Long = 0,
    val bookmarkedChapters: Long = 0,
    val historyEntries: Long = 0,
    val readDuration: Long = 0,
    val trackedWorks: Long = 0,
    val highlights: Long = 0,
    val mergedWorks: Long = 0,
) {
    val unreadChapters: Long
        get() = chapters - readChapters
}
