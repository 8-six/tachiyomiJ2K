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

    /** What the user framed of the picked picture, or all of one too large to store, as a file of its own. */
    @Suppress("UseDataClass") // A data class would compare the array by reference.
    class CoverFramed(
        val bytes: ByteArray,
    ) : EntryEditEvent

    /** J2K's "Use as is": the picked picture stays whole. */
    data object CoverUsedWhole : EntryEditEvent

    data object CoverFrameCancelled : EntryEditEvent

    data object CoverReset : EntryEditEvent

    /** One of the covers the trackers offer. */
    data class CoverChosen(
        val url: String,
    ) : EntryEditEvent

    /** An offered cover without a size came into view. */
    data class CoverSizeNeeded(
        val url: String,
    ) : EntryEditEvent

    /** Asks the services again after some could not be reached. */
    data object LookupRetried : EntryEditEvent

    data class Saved(
        val fields: WorkEditFields,
    ) : EntryEditEvent
}
