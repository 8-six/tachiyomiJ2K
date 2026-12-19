package eu.kanade.tachiyomi.feature.tracking.state

/** The part of each event that only changes what the sheet shows; the view model runs the tracker calls. */
fun TrackingSheetUiState.reduce(event: TrackingSheetEvent): TrackingSheetUiState =
    when (event) {
        is TrackingSheetEvent.QueryChanged -> copy(search = search?.copy(query = event.query))

        TrackingSheetEvent.SearchClosed -> copy(search = null)

        TrackingSheetEvent.DialogDismissed -> copy(dialog = null)

        TrackingSheetEvent.MessageShown -> copy(message = null)

        is TrackingSheetEvent.StatusClicked -> withLinkedDialog(TrackingDialog.Status(event.syncId))

        is TrackingSheetEvent.ScoreClicked -> withLinkedDialog(TrackingDialog.Score(event.syncId))

        is TrackingSheetEvent.ChaptersClicked -> withLinkedDialog(TrackingDialog.Chapters(event.syncId))

        is TrackingSheetEvent.DateEditClicked -> withLinkedDialog(TrackingDialog.ReadingDate(event.syncId, event.date))

        is TrackingSheetEvent.RemoveClicked -> withLinkedDialog(TrackingDialog.Remove(event.syncId))

        TrackingSheetEvent.Opened,
        is TrackingSheetEvent.AddClicked,
        is TrackingSheetEvent.TitleClicked,
        TrackingSheetEvent.SearchSubmitted,
        is TrackingSheetEvent.ReplaceChosen,
        is TrackingSheetEvent.StatusPicked,
        is TrackingSheetEvent.ScorePicked,
        is TrackingSheetEvent.ChaptersPicked,
        is TrackingSheetEvent.DatePicked,
        is TrackingSheetEvent.RemoveConfirmed,
        -> copy(dialog = null)

        is TrackingSheetEvent.ResultPicked,
        is TrackingSheetEvent.DateSuggestionUsed,
        is TrackingSheetEvent.DateRemoved,
        is TrackingSheetEvent.PrivateToggled,
        -> this
    }

// Each dialog edits a linked entry; a tap that raced an unlink opens nothing.
private fun TrackingSheetUiState.withLinkedDialog(dialog: TrackingDialog): TrackingSheetUiState =
    if (item(dialog.syncId)?.entry != null) copy(dialog = dialog) else this
