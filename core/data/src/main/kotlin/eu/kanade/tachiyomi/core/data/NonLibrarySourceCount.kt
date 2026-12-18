package eu.kanade.tachiyomi.core.data

/** A source and how many of its works sit in the database outside the library. */
data class NonLibrarySourceCount(
    val sourceId: Long,
    val works: Long,
)
