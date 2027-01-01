package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackerDetailsUiState(
    val settings: TrackerDetailsSettings = TrackerDetailsSettings(),
    val dialog: TrackerDetailsDialog? = null,
    /** The tracker that [TrackerDetailsDialog.TRACKER] is about. */
    val openTracker: Int? = null,
    /** The trackers' names by their id as a string, the keys of [TrackerDetailsOrder.TRACKERS]. */
    val trackerNames: Map<String, String> = emptyMap(),
)
