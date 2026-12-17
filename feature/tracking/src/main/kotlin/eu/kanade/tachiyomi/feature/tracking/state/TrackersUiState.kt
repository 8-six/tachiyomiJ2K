package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

@Immutable
data class TrackersUiState(
    val progress: TrackingProgressSettings = TrackingProgressSettings(),
    /** The trackers with an account, in J2K's order. */
    val services: List<TrackerAccount> = emptyList(),
    /** The enhanced trackers whose source is installed; J2K hides the others. */
    val enhanced: List<TrackerAccount> = emptyList(),
    /** Set while AniList's scoring type is read again. */
    val isScoringUpdating: Boolean = false,
    val dialog: TrackersDialog? = null,
    val message: TrackersMessage? = null,
    /** The authorization address to open in the browser, cleared once the screen opened it. */
    val authUrl: String? = null,
)

fun TrackersUiState.account(syncId: Int): TrackerAccount? =
    services.firstOrNull { it.syncId == syncId } ?: enhanced.firstOrNull { it.syncId == syncId }
