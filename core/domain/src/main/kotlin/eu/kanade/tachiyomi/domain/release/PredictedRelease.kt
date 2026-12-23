package eu.kanade.tachiyomi.domain.release

import java.time.LocalDate

data class PredictedRelease(
    val date: LocalDate,
    /** Null when the last chapters have no number, or their numbers do not grow. */
    val chapterNumber: Int?,
)
