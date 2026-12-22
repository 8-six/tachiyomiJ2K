package eu.kanade.tachiyomi.domain.release

/** What the release prediction reads about one library work. */
data class ReleaseHistory(
    /** The publishing status code sources report, in the order of `PublicationStatus`. */
    val status: Int,
    /** When the work joined the library, in epoch milliseconds. */
    val dateAdded: Long,
    val chapters: List<ReleaseChapter>,
)
