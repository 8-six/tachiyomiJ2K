package eu.kanade.tachiyomi.feature.tracking.state

/** The part of each event that only changes what the settings show; the view model logs in and out. */
fun TrackersUiState.reduce(event: TrackersEvent): TrackersUiState =
    when (event) {
        is TrackersEvent.UpdateAfterReadingToggled -> {
            copy(progress = progress.copy(isUpdatedAfterReading = event.isEnabled))
        }

        is TrackersEvent.UpdateWhenMarkedReadToggled -> {
            copy(progress = progress.copy(isUpdatedWhenMarkedRead = event.isEnabled))
        }

        is TrackersEvent.AutoSyncToggled -> {
            copy(progress = progress.copy(isAutoSyncedFromTrackers = event.isEnabled))
        }

        is TrackersEvent.LogoutClicked -> {
            if (account(event.syncId)?.isLogged == true) copy(dialog = TrackersDialog.Logout(event.syncId)) else this
        }

        TrackersEvent.LogoutConfirmed,
        TrackersEvent.ScoringUpdateClicked,
        TrackersEvent.DialogDismissed,
        -> {
            copy(dialog = null)
        }

        TrackersEvent.AuthUrlOpened -> {
            copy(authUrl = null)
        }

        TrackersEvent.MessageShown -> {
            copy(message = null)
        }

        TrackersEvent.Resumed,
        is TrackersEvent.LoginClicked,
        is TrackersEvent.CredentialsSubmitted,
        is TrackersEvent.EnhancedToggled,
        -> {
            this
        }
    }
