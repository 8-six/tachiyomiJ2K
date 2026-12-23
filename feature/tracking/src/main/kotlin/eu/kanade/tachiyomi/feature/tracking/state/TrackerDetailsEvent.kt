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

    /** A tracker of the "Details by tracker" list, to pick what may be taken from it. */
    data class TrackerFieldsOpened(
        val syncId: Int,
    ) : TrackerDetailsEvent

    /** The field keys [syncId] may provide; every field and no field are both stored as none, which is all. */
    data class TrackerFieldsPicked(
        val syncId: Int,
        val keys: Set<String>,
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

    /** A reordered list saved from its dialog; Reset only changes the dialog until it is saved. */
    data class OrderSaved(
        val order: TrackerDetailsOrder,
        val items: List<OrderedSelection.Item>,
    ) : TrackerDetailsEvent

    data class MangaBakaPicked(
        val details: MangaBakaDetails,
    ) : TrackerDetailsEvent

    data object DialogDismissed : TrackerDetailsEvent
}
