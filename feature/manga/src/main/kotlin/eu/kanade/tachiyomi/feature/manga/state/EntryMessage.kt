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
}
