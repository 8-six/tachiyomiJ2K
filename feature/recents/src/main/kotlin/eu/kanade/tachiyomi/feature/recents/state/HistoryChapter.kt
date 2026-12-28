package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import java.time.LocalDateTime

/** A chapter that was read. */
@Immutable
data class HistoryChapter(
    val path: String,
    val title: String,
    val number: Double?,
    val isRead: Boolean,
    /** The page it was left at, from 0. */
    val position: Long,
    /** For a novel, the share of its text that is left, from 0 to 100. */
    val pagesLeft: Long,
    /** [lastRead] where the user is. */
    val readAt: LocalDateTime,
    val lastRead: Long,
    val readDuration: Long,
)
