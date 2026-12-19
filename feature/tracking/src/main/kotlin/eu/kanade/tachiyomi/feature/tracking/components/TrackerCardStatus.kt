package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.runtime.Immutable

/** The tracker's card state that isn't the tracker's own: a call in flight, or a failed last call. */
@Immutable
data class TrackerCardStatus(
    val isBusy: Boolean = false,
    val isFailed: Boolean = false,
)
