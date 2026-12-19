package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent

/** What the tracking sheet reports: events for its view model, and the way to the tracking settings to log in. */
@Immutable
data class TrackingSheetActions(
    val onEvent: (TrackingSheetEvent) -> Unit = {},
    val onLogin: () -> Unit = {},
)
