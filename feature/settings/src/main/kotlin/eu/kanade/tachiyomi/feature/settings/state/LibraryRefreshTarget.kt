package eu.kanade.tachiyomi.feature.settings.state

/** What J2K's Advanced > Library refresh rows send the library update job to fetch. */
enum class LibraryRefreshTarget {
    COVERS,
    METADATA,
    TRACKING,
}
