package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.recents.RecentsWork

/**
 * One History row. J2K folds the other chapters of the same work read in the same period into
 * [extraChapters]; when the newest of them is read, the row offers the next unread chapter instead
 * and [isNextChapter] is true.
 */
@Immutable
data class HistoryItem(
    val key: String,
    val work: RecentsWork,
    val chapter: HistoryChapter,
    val lastRead: Long,
    val isNextChapter: Boolean,
    val extraChapters: List<HistoryChapter>,
)
