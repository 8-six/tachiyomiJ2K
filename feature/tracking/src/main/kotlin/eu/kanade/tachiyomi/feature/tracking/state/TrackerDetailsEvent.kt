package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection

sealed interface TrackerDetailsEvent {
    data class Toggled(
        val option: TrackerDetailsSwitch,
        val isEnabled: Boolean,
    ) : TrackerDetailsEvent

    data class DialogOpened(
        val dialog: TrackerDetailsDialog,
    ) : TrackerDetailsEvent

    /** The picked field keys; picking every field stores none, which J2K reads as all. */
    data class FieldsPicked(
        val keys: Set<String>,
    ) : TrackerDetailsEvent

    /** A tracker of the priority list, to pick what may be taken from it. */
    data class TrackerOpened(
        val syncId: Int,
    ) : TrackerDetailsEvent

    /** Whether [syncId] is used, and the field keys it may provide; every field is stored as none, which is all. */
    data class TrackerSaved(
        val syncId: Int,
        val isUsed: Boolean,
        val fields: Set<String>,
    ) : TrackerDetailsEvent

    data class CoverSelectionPicked(
        val value: String,
    ) : TrackerDetailsEvent

    data class TagsModePicked(
        val value: String,
    ) : TrackerDetailsEvent

    data class MinTagRankPicked(
        val value: Int,
    ) : TrackerDetailsEvent

    /** A reordered list: saved from its dialog, or the trackers as they are dropped. */
    data class OrderSaved(
        val order: TrackerDetailsOrder,
        val items: List<OrderedSelection.Item>,
    ) : TrackerDetailsEvent

    data class MangaBakaPicked(
        val details: MangaBakaDetails,
    ) : TrackerDetailsEvent

    /** Every setting of the page goes back to its default. */
    data object Restored : TrackerDetailsEvent

    data object DialogDismissed : TrackerDetailsEvent
}
