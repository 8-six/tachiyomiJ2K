package eu.kanade.tachiyomi.domain.release

/** The dates of one chapter, in epoch milliseconds; 0 when the source gave none. */
data class ReleaseChapter(
    val number: Double?,
    val dateUpload: Long,
    val dateFetch: Long,
)
