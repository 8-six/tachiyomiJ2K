package eu.kanade.tachiyomi.feature.manga.state

/** What the full cover's strip reports. Unlike the editor's, a choice there is stored at once. */
sealed interface EntryCoverEvent : EntryEditEvent {
    /** The full cover opened: its strip needs the trackers' covers. */
    data object Opened : EntryCoverEvent

    data class Picked(
        val url: String,
    ) : EntryCoverEvent

    /** Back to the source's own cover. */
    data object Restored : EntryCoverEvent
}
