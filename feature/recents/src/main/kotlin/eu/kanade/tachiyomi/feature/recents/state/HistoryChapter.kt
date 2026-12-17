package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** A chapter in a History row: the one the row opens, or one of its folded extra chapters. */
@Immutable
data class HistoryChapter(
    val path: String,
    val title: String,
    val number: Double?,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    val pagesLeft: Long,
    /** When the chapter was last read; 0 for the next unread chapter J2K puts in place of a read one. */
    val lastRead: Long,
    val readDuration: Long,
)
