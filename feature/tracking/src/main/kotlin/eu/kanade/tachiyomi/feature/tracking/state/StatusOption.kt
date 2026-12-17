package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.TrackStatusLabel

/** One status of a tracker's picker: the value it stores and its label. */
@Immutable
data class StatusOption(
    val value: Int,
    val label: TrackStatusLabel?,
)
