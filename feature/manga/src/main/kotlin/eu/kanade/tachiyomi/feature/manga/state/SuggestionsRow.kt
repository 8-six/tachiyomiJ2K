package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** One row of the suggestions screen: the source's title search, or a tracker's recommendations. */
@Immutable
data class SuggestionsRow(
    val name: String,
    /** The recommending tracker; null for the source's row. */
    val trackerId: Int? = null,
    val status: Status = Status.LOADING,
    val items: List<EntrySuggestion> = emptyList(),
) {
    val id: String
        get() = trackerId?.let { id -> "tracker_$id" } ?: SOURCE_ROW_ID

    enum class Status { LOADING, LOADED, FAILED }

    companion object {
        const val SOURCE_ROW_ID = "source"
    }
}
