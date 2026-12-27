package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.SourcesSort

sealed interface SourcesFilterEvent {
    data object SearchOpened : SourcesFilterEvent

    data object SearchClosed : SourcesFilterEvent

    data class QueryChanged(
        val query: String,
    ) : SourcesFilterEvent

    data class LanguageToggled(
        val language: String,
        val isEnabled: Boolean,
    ) : SourcesFilterEvent

    /** Opens or closes the sources of a language in the list; it does not turn the language on. */
    data class LanguageFolded(
        val language: String,
        val isOpen: Boolean,
    ) : SourcesFilterEvent

    /** The "All sources" checkbox of a language. */
    data class LanguageSourcesToggled(
        val language: String,
        val isChecked: Boolean,
    ) : SourcesFilterEvent

    data class SourceToggled(
        val sourceId: Long,
        val isChecked: Boolean,
    ) : SourcesFilterEvent

    data class SortSelected(
        val sort: SourcesSort,
    ) : SourcesFilterEvent

    /** Enable or disable all: the sources of enabled languages that match the query. */
    data class AllToggled(
        val isEnabled: Boolean,
    ) : SourcesFilterEvent

    data object NoticeShown : SourcesFilterEvent
}
