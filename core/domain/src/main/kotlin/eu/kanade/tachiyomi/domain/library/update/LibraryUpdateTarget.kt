package eu.kanade.tachiyomi.domain.library.update

enum class LibraryUpdateTarget {
    CHAPTERS,
    DETAILS,

    /** Old J2K's Refresh library covers: only the cover URL follows the source. */
    COVERS,
    TRACKING,
}
