package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

/** J2K's "Progress" category of the tracking settings. */
@Immutable
data class TrackingProgressSettings(
    val isUpdatedAfterReading: Boolean = true,
    val isUpdatedWhenMarkedRead: Boolean = false,
    val isAutoSyncedFromTrackers: Boolean = false,
)
