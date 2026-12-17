package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** One row of the J2K Recents tab, which mixes the three kinds of recent activity. */
@Immutable
sealed interface RecentsEntry {
    val key: String

    /** A work the user is reading: the chapter to continue, as a History row. */
    data class Reading(
        val item: HistoryItem,
    ) : RecentsEntry {
        override val key: String = "reading|${item.key}"
    }

    /** A library work with new chapters: the first new one to read, as an Updates row. */
    data class NewChapter(
        val item: UpdatesItem,
    ) : RecentsEntry {
        override val key: String = "new|${item.key}"
    }

    /** A work added to the library, with its first unread chapter. */
    data class Addition(
        val item: UpdatesItem,
        val dateAdded: Long,
    ) : RecentsEntry {
        override val key: String = "added|${item.key}"
    }
}
