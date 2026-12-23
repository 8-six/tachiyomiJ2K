package eu.kanade.tachiyomi.feature.manga.state

sealed interface EntryEditEvent {
    data object Opened : EntryEditEvent

    data object Dismissed : EntryEditEvent

    data class CoverPicked(
        val uri: String,
    ) : EntryEditEvent

    /** J2K's "Paste" and "Replace" of the details' cover: opens the editor with the picture at [uri] to be saved. */
    data class OpenedWithCover(
        val uri: String,
    ) : EntryEditEvent

    data object CoverReset : EntryEditEvent

    /** One of the covers the trackers offer. */
    data class CoverChosen(
        val url: String,
    ) : EntryEditEvent

    /** Asks the services again after some could not be reached. */
    data object LookupRetried : EntryEditEvent

    data class Saved(
        val fields: WorkEditFields,
    ) : EntryEditEvent
}
