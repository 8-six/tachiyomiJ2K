package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackerDetailsUiState(
    val settings: TrackerDetailsSettings = TrackerDetailsSettings(),
    val dialog: TrackerDetailsDialog? = null,
)
