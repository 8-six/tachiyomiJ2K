package eu.kanade.tachiyomi.feature.tracking.state

/** The part of each event that only changes what the sheet shows; the view model runs the tracker calls. */
fun TrackingSheetUiState.reduce(event: TrackingSheetEvent): TrackingSheetUiState =
    when (event) {
        is TrackingSheetEvent.QueryChanged -> copy(search = search?.copy(query = event.query))

        is TrackingSheetEvent.ResultSelected -> copy(search = search?.copy(pickedIndex = event.index))

        TrackingSheetEvent.SearchClosed -> copy(search = null)

        TrackingSheetEvent.DialogDismissed,
        TrackingSheetEvent.Opened,
        -> copy(dialog = null)

        TrackingSheetEvent.MessageShown -> copy(message = null)

        TrackingSheetEvent.AuthUrlOpened -> copy(authUrl = null)

        is TrackingSheetEvent.OpenDialog -> withLinkedDialog(event.dialog)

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

        TrackingSheetEvent.RefreshClicked,
        is TrackingSheetEvent.LoginClicked,
        is TrackingSheetEvent.CredentialsSubmitted,
        is TrackingSheetEvent.BrowserReturned,
        is TrackingSheetEvent.ChaptersStepped,
        is TrackingSheetEvent.ResultPicked,
        is TrackingSheetEvent.DateSuggestionUsed,
        is TrackingSheetEvent.DateRemoved,
        is TrackingSheetEvent.PrivateToggled,
        -> this
    }

// Each dialog edits a linked entry; a tap that raced an unlink opens nothing.
private fun TrackingSheetUiState.withLinkedDialog(dialog: TrackingDialog): TrackingSheetUiState =
    if (item(dialog.syncId)?.entry != null) copy(dialog = dialog) else this
