package eu.kanade.tachiyomi.feature.manga.state

sealed interface EntryEditEvent {
    data object Opened : EntryEditEvent

    data object Dismissed : EntryEditEvent

    data class CoverPicked(
        val uri: String,
    ) : EntryEditEvent

    data object CoverReset : EntryEditEvent

    data class Saved(
        val fields: WorkEditFields,
    ) : EntryEditEvent
}
