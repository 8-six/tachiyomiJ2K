package eu.kanade.tachiyomi.feature.manga.state

/** What changes the header alone: its folded description and the cover's color. */
sealed interface EntryHeaderEvent : EntryEvent {
    data object DescriptionToggled : EntryHeaderEvent

    data class CoverAccentRead(
        val accent: Int?,
    ) : EntryHeaderEvent
}
