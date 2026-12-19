package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The suggestions and related rows of the details screen. J2K hides a row while it has nothing to show. */
@Immutable
data class EntrySuggestions(
    val status: Status = Status.HIDDEN,
    val items: List<EntrySuggestion> = emptyList(),
    /** The trackers' sequels, prequels and other related works, in J2K's order. */
    val relations: List<EntrySuggestion> = emptyList(),
    /** Whether the sort sheet offers the switch: J2K leaves it out for local and merged works. */
    val isRowToggleable: Boolean = false,
    val isRowEnabled: Boolean = true,
    /** A tapped suggestion, stored and ready to open. */
    val openedEntry: WorkKey? = null,
    /** A tapped tracker entry, whose title is searched in every source. */
    val searchedTitle: String? = null,
) {
    enum class Status { HIDDEN, LOADING, LOADED, FAILED }
}
