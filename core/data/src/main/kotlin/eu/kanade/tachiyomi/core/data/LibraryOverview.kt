package eu.kanade.tachiyomi.core.data

/** Totals of J2K's statistics screen, counted over the works in the library. */
data class LibraryOverview(
    val works: Long = 0,
    val localWorks: Long = 0,
    val chapters: Long = 0,
    val readChapters: Long = 0,
    val trackedWorks: Long = 0,
    val sources: Long = 0,
    val readDuration: Long = 0,
)
