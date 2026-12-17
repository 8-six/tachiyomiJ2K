package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

/** The search that replaces the tracker list while the user picks the entry to link. */
@Immutable
data class TrackSearchState(
    val syncId: Int,
    val query: String,
    val isLoading: Boolean = false,
    val results: List<TrackSearchResult> = emptyList(),
    val error: TrackingError? = null,
    /** Set by J2K's "Add tracking privately": every pick adds privately. */
    val isPrivate: Boolean = false,
    val isPrivateSupported: Boolean = false,
    /** The address of the entry linked now, marked in the results. */
    val linkedUrl: String? = null,
)
