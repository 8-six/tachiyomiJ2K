package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** A snackbar after a bulk action; [id] tells two equal actions apart so each one shows. */
@Immutable
sealed interface LibraryNotice {
    val id: Long

    /** Whether the snackbar offers Undo. */
    val isUndoable: Boolean get() = true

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

    /** J2K's "Removed from library", with Undo; the downloads go once it is dismissed. */
    data class Removed(
        override val id: Long,
    ) : LibraryNotice

    /** J2K's bulk edit saved over the picked works, with Undo. */
    data class WorksEdited(
        override val id: Long,
    ) : LibraryNotice

    /** The downloads of the picked works were deleted; nothing to undo. */
    data class DownloadsDeleted(
        override val id: Long,
    ) : LibraryNotice {
        override val isUndoable: Boolean get() = false
    }

    /** How many chapters a download queued; nothing to undo. */
    data class DownloadsQueued(
        override val id: Long,
        val count: Int,
    ) : LibraryNotice {
        override val isUndoable: Boolean get() = false
    }

    /** The update of [name], or of the library when null, already waited; the one that runs has its own notice. */
    data class UpdateQueued(
        override val id: Long,
        val name: String?,
    ) : LibraryNotice {
        override val isUndoable: Boolean get() = false
    }
}
