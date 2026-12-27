package eu.kanade.tachiyomi.feature.manga.state

sealed interface EntryEditEvent {
    /** What the frame of a cover answers. */
    sealed interface Frame : EntryEditEvent

    data object Opened : EntryEditEvent

    data object Dismissed : EntryEditEvent

    data class CoverPicked(
        val uri: String,
    ) : EntryEditEvent

    /** J2K's "Paste" and "Replace" of the details' cover: opens the editor with the picture at [uri] to be saved. */
    data class OpenedWithCover(
        val uri: String,
    ) : EntryEditEvent

    /** What the user framed of a picture, or all of one too large to store, as a file of its own. */
    @Suppress("UseDataClass") // A data class would compare the array by reference.
    class CoverFramed(
        val bytes: ByteArray,
    ) : Frame

    /** J2K's "Use as is": the picked picture stays whole. */
    data object CoverUsedWhole : Frame

    data object CoverFrameCancelled : Frame

    data object CoverReset : EntryEditEvent

    /** One of the covers the trackers offer. */
    data class CoverChosen(
        val url: String,
    ) : EntryEditEvent

    /** The work's own cover again, instead of one the trackers offer. */
    data object CoverKept : EntryEditEvent

    /** The cover shown could not be read to frame it. */
    data object CoverNotRead : Frame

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
