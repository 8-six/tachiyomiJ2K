package eu.kanade.tachiyomi.feature.manga.state

/** Selection mode on the chapter list; the bulk actions on the picked chapters are [EntryBulkAction]s. */
sealed interface EntrySelectionEvent : EntryEvent {
    /** Starts the selection, or selects every chapter from the anchor to this one when it has started. */
    data class LongPressed(
        val path: String,
    ) : EntrySelectionEvent

    /** A tap while selecting adds or removes the chapter; removing the last one ends the selection. */
    data class Toggled(
        val path: String,
    ) : EntrySelectionEvent

    /** J2K's "Custom range": the next tap picks the first chapter and the one after it the last, then [action] runs. */
    data class RangeStarted(
        val action: EntryBulkAction,
    ) : EntrySelectionEvent

    data object AllSelected : EntrySelectionEvent

    data object Inverted : EntrySelectionEvent

    data object Cleared : EntrySelectionEvent
}
