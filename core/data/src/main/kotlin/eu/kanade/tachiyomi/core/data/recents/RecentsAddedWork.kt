package eu.kanade.tachiyomi.core.data.recents

/** A work in the library and when it was added, for J2K's "New additions" in Recents. */
data class RecentsAddedWork(
    val work: RecentsWork,
    val dateAdded: Long,
)
