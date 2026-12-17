package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** A snackbar after a bulk action; [id] tells two equal actions apart so each one shows. */
@Immutable
sealed interface LibraryNotice {
    val id: Long

    /** J2K's "Marked as read" or "Marked as unread", with Undo. */
    data class ReadMarked(
        override val id: Long,
        val isRead: Boolean,
    ) : LibraryNotice

    /** J2K's "Moved to …", or a plain "Categories updated" when the works ended in several, with Undo. */
    data class CategoriesSet(
        override val id: Long,
        val movedTo: String?,
    ) : LibraryNotice
}
