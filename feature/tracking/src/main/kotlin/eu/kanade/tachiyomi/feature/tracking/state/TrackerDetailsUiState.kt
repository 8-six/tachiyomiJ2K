package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackerDetailsUiState(
    val settings: TrackerDetailsSettings = TrackerDetailsSettings(),
    val dialog: TrackerDetailsDialog? = null,
    /** The tracker whose details are being picked, over the list of [TrackerDetailsDialog.TRACKER_FIELDS]. */
    val fieldsTracker: Int? = null,
    /** The trackers' names by their id as a string, the keys of [TrackerDetailsOrder.TRACKERS]. */
    val trackerNames: Map<String, String> = emptyMap(),
)
