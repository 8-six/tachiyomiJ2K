package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.TrackStatusLabel

/** A work's entry on one tracker, as J2K's tracking card shows it. */
@Immutable
data class TrackedEntry(
    val title: String,
    val url: String,
    /** Null for a status the tracker has no label for, which J2K shows as unknown. */
    val status: TrackStatusLabel?,
    val lastChapterRead: Int,
    val totalChapters: Int,
    /** The tracker's own display of the score, null while the entry has none. */
    val score: String?,
    /** The position of [score] in the tracker's score list, for the score picker. */
    val scoreIndex: Int,
    val startedAt: Long,
    val finishedAt: Long,
    /** The history's date that J2K offers for each reading date, null when it offers none. */
    val startSuggestion: Long? = null,
    val finishSuggestion: Long? = null,
    val isPrivate: Boolean,
)

/** The chapters read after [delta] more, or null when that goes under zero or past the tracker's total. */
internal fun TrackedEntry.stepped(delta: Int): Int? {
    val chapters = lastChapterRead + delta
    val isPastEnd = delta > 0 && totalChapters in 1..<chapters

    return chapters.takeUnless { it < 0 || isPastEnd }
}
