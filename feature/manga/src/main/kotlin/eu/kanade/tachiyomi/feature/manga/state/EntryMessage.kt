package eu.kanade.tachiyomi.feature.manga.state

/** A one-time note the screen shows, then reports with [EntryWorkEvent.MessageShown]. */
sealed interface EntryMessage {
    /** [reason] is the source's own message, when it gave one. */
    data class RefreshFailed(
        val reason: String?,
    ) : EntryMessage

    data object SourceUnavailable : EntryMessage

    data object LinkUnavailable : EntryMessage

    /** The work left the library; [EntryWorkEvent.RemovalUndone] puts it back. */
    data object RemovedFromLibrary : EntryMessage

    /** [chapters] went into the book; [skipped] were not downloaded or could not be read. */
    data class EpubExported(
        val chapters: Int,
        val skipped: Int,
    ) : EntryMessage

    /** No chapter of the choice is downloaded, so there is nothing to put in a book. */
    data object EpubNothingToExport : EntryMessage

    /** [reason] is the system's message, when it gave one. */
    data class EpubExportFailed(
        val reason: String?,
    ) : EntryMessage
}
