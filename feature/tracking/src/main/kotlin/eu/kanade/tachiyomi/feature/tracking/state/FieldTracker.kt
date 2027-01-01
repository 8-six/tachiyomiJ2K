package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection

/** A tracker details are taken from: whether it is used, and the field keys it may provide, where none is all. */
@Immutable
data class FieldTracker(
    val syncId: Int,
    val name: String,
    val fields: Set<String>,
    val isUsed: Boolean,
) {
    /** Its key in [TrackerDetailsOrder.TRACKERS]. */
    val key: String
        get() = syncId.toString()
}

/** The trackers in the user's order, with what each provides. */
internal fun TrackerDetailsUiState.fieldTrackers(): List<FieldTracker> =
    settings.items(TrackerDetailsOrder.TRACKERS).mapNotNull { item ->
        val syncId = item.key.toIntOrNull()
        val name = trackerNames[item.key]

        if (syncId == null || name == null) {
            null
        } else {
            FieldTracker(
                syncId = syncId,
                name = name,
                fields = settings.trackerFields[syncId].orEmpty(),
                isUsed = item.isEnabled,
            )
        }
    }

/** The list as [TrackerDetailsOrder.TRACKERS] stores it. */
internal fun List<FieldTracker>.toOrder(): List<OrderedSelection.Item> =
    map { OrderedSelection.Item(key = it.key, isEnabled = it.isUsed) }
