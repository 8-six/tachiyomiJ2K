package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction

/** Actions on one chapter row, each naming the chapter by its path. */
sealed interface EntryChapterEvent {
    val path: String

    data class ReadToggled(
        override val path: String,
    ) : EntryChapterEvent

    /** J2K's "Mark previous as read" and "Mark previous as unread". */
    data class PreviousMarked(
        override val path: String,
        val isRead: Boolean,
    ) : EntryChapterEvent

    data class BookmarkToggled(
        override val path: String,
    ) : EntryChapterEvent

    /** A [color] other than 0, the default, bookmarks the chapter too, as J2K's bookmark color picker does. */
    data class BookmarkColorSet(
        override val path: String,
        val color: Int,
    ) : EntryChapterEvent

    data class DownloadRequested(
        override val path: String,
        val action: ChapterDownloadAction,
    ) : EntryChapterEvent

    /** J2K's "Hide chapter" and "Unhide chapter". */
    data class HiddenToggled(
        override val path: String,
    ) : EntryChapterEvent

    data class Shared(
        override val path: String,
    ) : EntryChapterEvent

    data class OpenedInBrowser(
        override val path: String,
    ) : EntryChapterEvent
}
