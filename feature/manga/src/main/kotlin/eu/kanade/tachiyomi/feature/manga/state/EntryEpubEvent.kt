package eu.kanade.tachiyomi.feature.manga.state

/** "Export as EPUB" on a novel's page. */
sealed interface EntryEpubEvent : EntryWorkEvent {
    /** The menu entry: asks where to save the downloaded chapters, or the picked ones, as a book. */
    data object Opened : EntryEpubEvent

    /** The file creator closed with the document at [uri], or with null when the user backed out. */
    data class TargetPicked(
        val uri: String?,
    ) : EntryEpubEvent
}
