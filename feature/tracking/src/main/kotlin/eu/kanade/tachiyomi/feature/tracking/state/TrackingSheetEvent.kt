package eu.kanade.tachiyomi.feature.tracking.state

sealed interface TrackingSheetEvent {
    /** A change to the linked entry, sent to the tracker. */
    sealed interface Edit : TrackingSheetEvent

    /** The sheet was opened: the tracks are read again, since reading may have changed them. */
    data object Opened : TrackingSheetEvent

    /** J2K's "Add tracking": a search, or a match on the source's own server for an enhanced tracker. */
    data class AddClicked(
        val syncId: Int,
        val isPrivate: Boolean = false,
    ) : TrackingSheetEvent

    /** The linked entry's title: search again to link another entry; an enhanced tracker unlinks. */
    data class TitleClicked(
        val syncId: Int,
    ) : TrackingSheetEvent

    data class QueryChanged(
        val query: String,
    ) : TrackingSheetEvent

    data object SearchSubmitted : TrackingSheetEvent

    data object SearchClosed : TrackingSheetEvent

    data class ResultPicked(
        val index: Int,
        val isPrivate: Boolean,
    ) : TrackingSheetEvent

    data class ReplaceChosen(
        val isRemovingOld: Boolean,
    ) : TrackingSheetEvent

    data class StatusClicked(
        val syncId: Int,
    ) : TrackingSheetEvent

    data class StatusPicked(
        val status: Int,
    ) : Edit

    data class ScoreClicked(
        val syncId: Int,
    ) : TrackingSheetEvent

    data class ScorePicked(
        val index: Int,
    ) : Edit

    data class ChaptersClicked(
        val syncId: Int,
    ) : TrackingSheetEvent

    data class ChaptersPicked(
        val chapters: Int,
    ) : Edit

    data class DateEditClicked(
        val syncId: Int,
        val date: TrackDate,
    ) : TrackingSheetEvent

    /** The date picked in the date picker, as the picker gives it: midnight UTC of that day. */
    data class DatePicked(
        val utcMillis: Long,
    ) : Edit

    data class DateSuggestionUsed(
        val syncId: Int,
        val date: TrackDate,
    ) : Edit

    data class DateRemoved(
        val syncId: Int,
        val date: TrackDate,
    ) : Edit

    data class PrivateToggled(
        val syncId: Int,
    ) : Edit

    data class RemoveClicked(
        val syncId: Int,
    ) : TrackingSheetEvent

    data class RemoveConfirmed(
        val isAlsoFromService: Boolean,
    ) : TrackingSheetEvent

    data object DialogDismissed : TrackingSheetEvent

    data object MessageShown : TrackingSheetEvent
}
