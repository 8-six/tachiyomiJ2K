package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The suggestions row of the details screen. J2K hides the row while it has nothing to show. */
@Immutable
data class EntrySuggestions(
    val status: Status = Status.HIDDEN,
    val items: List<EntrySuggestion> = emptyList(),
    /** A tapped suggestion, stored and ready to open. */
    val openedEntry: WorkKey? = null,
) {
    enum class Status { HIDDEN, LOADING, LOADED, FAILED }
}
