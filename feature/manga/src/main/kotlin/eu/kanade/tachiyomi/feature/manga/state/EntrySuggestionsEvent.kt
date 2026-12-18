package eu.kanade.tachiyomi.feature.manga.state

sealed interface EntrySuggestionsEvent {
    /** The row's place in the list came on screen; searching starts only then. */
    data class Shown(
        val title: String,
    ) : EntrySuggestionsEvent

    data class Retried(
        val title: String,
    ) : EntrySuggestionsEvent

    data class Clicked(
        val suggestion: EntrySuggestion,
    ) : EntrySuggestionsEvent

    data object EntryOpened : EntrySuggestionsEvent
}
