package eu.kanade.tachiyomi.feature.tracking.state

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

    data class CoverSelectionPicked(
        val value: String,
    ) : TrackerDetailsEvent

    data class TagsModePicked(
        val value: String,
    ) : TrackerDetailsEvent

    data class MinTagRankPicked(
        val value: Int,
    ) : TrackerDetailsEvent

    data object DialogDismissed : TrackerDetailsEvent
}
