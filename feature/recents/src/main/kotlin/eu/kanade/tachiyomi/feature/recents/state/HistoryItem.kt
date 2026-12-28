package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import java.time.LocalDate

/** A work in the History page, with the chapters of it that were read in one period, the last read first. */
@Immutable
data class HistoryItem(
    val key: String,
    val work: RecentsWork,
    /** The day its last chapter was read. */
    val date: LocalDate,
    val readChapters: List<HistoryChapter>,
    /** Where to go on: the chapter that was left in the middle, or the next unread one. */
    val nextChapterPath: String,
)
