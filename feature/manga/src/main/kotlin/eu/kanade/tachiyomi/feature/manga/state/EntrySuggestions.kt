package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The related works and the suggestions of the details screen, one row that hides while it has neither. */
@Immutable
data class EntrySuggestions(
    val status: Status = Status.HIDDEN,
    val items: List<EntrySuggestion> = emptyList(),
    /** The trackers' sequels, prequels and other related works, in J2K's order. */
    val relations: List<EntrySuggestion> = emptyList(),
    /** Whether the filter menu offers the switch: J2K leaves it out for local and merged works. */
    val isRowToggleable: Boolean = false,
    val isRowEnabled: Boolean = true,
    /** A tapped suggestion, stored and ready to open. */
    val openedEntry: WorkKey? = null,
    /** A tapped tracker entry, whose title is searched in every source. */
    val searchedTitle: String? = null,
) {
    /** [PENDING] holds the row's room until its search starts, and [HIDDEN] is also a search that found nothing. */
    enum class Status { HIDDEN, PENDING, LOADING, LOADED, FAILED }
}
