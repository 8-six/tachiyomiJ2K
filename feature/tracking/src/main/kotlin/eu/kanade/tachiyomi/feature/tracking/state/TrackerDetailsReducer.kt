package eu.kanade.tachiyomi.feature.tracking.state

/** What each event changes on the screen; the view model writes the same change to the preferences. */
fun TrackerDetailsUiState.reduce(event: TrackerDetailsEvent): TrackerDetailsUiState =
    when (event) {
        is TrackerDetailsEvent.Toggled -> {
            val enabled = if (event.isEnabled) settings.enabled + event.option else settings.enabled - event.option

            copy(settings = settings.copy(enabled = enabled))
        }

        is TrackerDetailsEvent.DialogOpened -> {
            copy(dialog = event.dialog)
        }

        is TrackerDetailsEvent.TrackerOpened -> {
            copy(dialog = TrackerDetailsDialog.TRACKER, openTracker = event.syncId)
        }

        // The view model reads these back from the preferences, which normalize them.
        is TrackerDetailsEvent.FieldsPicked,
        is TrackerDetailsEvent.CoverSelectionPicked,
        is TrackerDetailsEvent.TagsModePicked,
        is TrackerDetailsEvent.MinTagRankPicked,
        is TrackerDetailsEvent.OrderSaved,
        is TrackerDetailsEvent.MangaBakaPicked,
        is TrackerDetailsEvent.TrackerSaved,
        TrackerDetailsEvent.Restored,
        TrackerDetailsEvent.DialogDismissed,
        -> {
            copy(dialog = null, openTracker = null)
        }
    }
