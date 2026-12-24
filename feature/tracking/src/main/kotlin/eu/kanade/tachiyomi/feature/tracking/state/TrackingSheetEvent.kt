package eu.kanade.tachiyomi.feature.tracking.state

sealed interface TrackingSheetEvent {
    /** A change to the linked entry, sent to the tracker. */
    sealed interface Edit : TrackingSheetEvent

    /** A tap that opens [dialog] over the sheet, for a linked tracker only. */
    sealed interface OpenDialog : TrackingSheetEvent {
        val dialog: TrackingDialog
    }

    /** The linked entries are read again, then refreshed from their trackers when online. */
    sealed interface Refresh : TrackingSheetEvent

    /** The sheet was opened. */
    data object Opened : Refresh

    /** The user asked to refresh every linked tracker. */
    data object RefreshClicked : Refresh

    /** The user came back from the browser, where the entry of [syncId] may have been changed. */
    data class BrowserReturned(
        val syncId: Int,
    ) : Refresh

    /** J2K's "Edit trackers": the status, progress and score of every linked tracker in one list. */
    data class EditorToggled(
        val isOpen: Boolean,
    ) : TrackingSheetEvent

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
    ) : OpenDialog {
        override val dialog: TrackingDialog
            get() = TrackingDialog.Status(syncId)
    }

    data class StatusPicked(
        val status: Int,
    ) : Edit

    data class ScoreClicked(
        val syncId: Int,
    ) : OpenDialog {
        override val dialog: TrackingDialog
            get() = TrackingDialog.Score(syncId)
    }

    data class ScorePicked(
        val index: Int,
    ) : Edit

    data class ChaptersClicked(
        val syncId: Int,
    ) : OpenDialog {
        override val dialog: TrackingDialog
            get() = TrackingDialog.Chapters(syncId)
    }

    data class ChaptersPicked(
        val chapters: Int,
    ) : Edit

    /** One chapter more or less in the editor. The number shows at once; quick taps send only the last one. */
    data class ChaptersStepped(
        val syncId: Int,
        val delta: Int,
    ) : Edit

    data class DateEditClicked(
        val syncId: Int,
        val date: TrackDate,
    ) : OpenDialog {
        override val dialog: TrackingDialog
            get() = TrackingDialog.ReadingDate(syncId = syncId, date = date)
    }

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
    ) : OpenDialog {
        override val dialog: TrackingDialog
            get() = TrackingDialog.Remove(syncId)
    }

    data class RemoveConfirmed(
        val isAlsoFromService: Boolean,
    ) : TrackingSheetEvent

    /** A step of a login started from the sheet. */
    sealed interface Login : TrackingSheetEvent

    /** The log in button of a tracker's card: that tracker's login starts, and the sheet stays. */
    data class LoginClicked(
        val syncId: Int,
    ) : Login

    data class CredentialsSubmitted(
        val username: String,
        val password: String,
    ) : Login {
        override fun toString(): String = "CredentialsSubmitted"
    }

    /** The browser was sent to the authorization page. */
    data object AuthUrlOpened : TrackingSheetEvent

    data object DialogDismissed : TrackingSheetEvent

    data object MessageShown : TrackingSheetEvent
}
