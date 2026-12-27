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

    /** The filter menu's switch shows or hides the row for every work. */
    data class RowToggled(
        val isEnabled: Boolean,
    ) : EntrySuggestionsEvent

    data object EntryOpened : EntrySuggestionsEvent

    data object SearchOpened : EntrySuggestionsEvent
}
