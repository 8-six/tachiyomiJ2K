package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.domain.release.ReleaseConfidence

/** One predicted release of a work, on the day its [UpcomingDay] names. */
@Immutable
data class UpcomingRelease(
    val key: String,
    val work: RecentsWork,
    val chapterNumber: Int?,
    val intervalDays: Int,
    val confidence: ReleaseConfidence,
)
