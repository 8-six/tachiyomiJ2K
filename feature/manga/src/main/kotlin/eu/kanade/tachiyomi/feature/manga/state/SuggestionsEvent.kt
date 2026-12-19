package eu.kanade.tachiyomi.feature.manga.state

sealed interface SuggestionsEvent {
    data class RowOpened(
        val rowId: String,
    ) : SuggestionsEvent

    data object RowClosed : SuggestionsEvent

    data class RowRetried(
        val rowId: String,
    ) : SuggestionsEvent

    data class Clicked(
        val suggestion: EntrySuggestion,
    ) : SuggestionsEvent

    data object EntryOpened : SuggestionsEvent

    data object SearchOpened : SuggestionsEvent
}
