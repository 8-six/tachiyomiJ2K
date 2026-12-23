package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata

/** A tracker of the "Details by tracker" list, with the field keys it may provide; none is all of them. */
@Immutable
data class FieldTracker(
    val syncId: Int,
    val name: String,
    val keys: Set<String>,
) {
    val isLimited: Boolean
        get() = TrackWorkMetadata.Field.fromKeys(keys).size < TrackWorkMetadata.Field.entries.size
}

/** The trackers details are taken from, in the user's order. One turned off there provides nothing to limit. */
internal fun TrackerDetailsUiState.fieldTrackers(): List<FieldTracker> =
    settings
        .items(TrackerDetailsOrder.TRACKERS)
        .filter { it.isEnabled }
        .mapNotNull { item ->
            val syncId = item.key.toIntOrNull()
            val name = trackerNames[item.key]

            if (syncId == null || name == null) {
                null
            } else {
                FieldTracker(syncId = syncId, name = name, keys = settings.trackerFields[syncId].orEmpty())
            }
        }
