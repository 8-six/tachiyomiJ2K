package eu.kanade.tachiyomi.domain.library

data class LibraryCover(
    val thumbnailUrl: String? = null,
    val hasCustomCover: Boolean = false,
    /** Changes when the custom cover is replaced, so image caches don't show the old one. */
    val customCoverRevision: Long = 0L,
)
