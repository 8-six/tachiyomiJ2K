package eu.kanade.tachiyomi.core.track

/**
 * One work tracked on one tracker. Immutable: every tracker call returns the updated copy.
 *
 * [libraryId] is the entry id in the user's list on the tracker, when the tracker has one.
 */
@Suppress("DataClassContainsFunctions") // The one copy helper J2K's Track had, kept beside the fields it copies.
data class Track(
    val syncId: Int,
    val id: Long? = null,
    val workId: Long = 0,
    val mediaId: Long = 0,
    val libraryId: Long? = null,
    val title: String = "",
    val lastChapterRead: Float = 0f,
    val totalChapters: Int = 0,
    val score: Float = 0f,
    val status: Int = 0,
    val startedReadingDate: Long = 0,
    val finishedReadingDate: Long = 0,
    val trackingUrl: String = "",
    val isPrivate: Boolean = false,
) {
    /** This track with the user's own progress, score, status, dates and privacy taken from [other]. */
    fun withPersonalFrom(other: Track): Track =
        copy(
            lastChapterRead = other.lastChapterRead,
            score = other.score,
            status = other.status,
            startedReadingDate = other.startedReadingDate,
            finishedReadingDate = other.finishedReadingDate,
            isPrivate = other.isPrivate,
        )
}
