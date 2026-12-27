package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

/** One tracker in the tracking sheet: logged out, logged in without a link, or linked to an [entry]. */
@Immutable
data class TrackerItem(
    val syncId: Int,
    val name: String,
    val isLogged: Boolean,
    val isEnhanced: Boolean,
    val entry: TrackedEntry? = null,
    val statuses: List<StatusOption> = emptyList(),
    /** Empty for a tracker without scores, which hides J2K's score cell. */
    val scores: List<String> = emptyList(),
    val isPrivateSupported: Boolean = false,
    val hasReadingDates: Boolean = false,
    val isRemovableFromService: Boolean = false,
) {
    /** An [entry] outlives a log out, but can't be changed until the next login. */
    val isLinked: Boolean
        get() = isLogged && entry != null
}
