package eu.kanade.tachiyomi.feature.tracking.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.Anilist
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.feature.tracking.TrackingIoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * J2K's tracking settings: the progress options, each tracker's login and logout, and the enhanced trackers whose
 * source is installed. Browser logins finish in [TrackerLoginSessions], which outlives this screen.
 */
@Inject
class TrackersViewModel(
    private val preferences: Preferences,
    private val catalog: TrackerCatalog,
    private val sessions: TrackerLoginSessions,
    @param:TrackingIoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val _state = MutableStateFlow(TrackersUiState(progress = progress()))
    private var busy: Set<Int> = emptySet()

    val state: StateFlow<TrackersUiState> = _state.asStateFlow()

    init {
        refresh()
        viewModelScope.launch { sessions.statuses.collect(::onLoginStatuses) }
    }

    fun onEvent(event: TrackersEvent) {
        val dialog = _state.value.dialog

        _state.update { it.reduce(event) }

        when (event) {
            TrackersEvent.Resumed -> refresh()

            is TrackersEvent.UpdateAfterReadingToggled -> preferences.autoUpdateTrack().set(event.isEnabled)

            is TrackersEvent.UpdateWhenMarkedReadToggled -> preferences.trackMarkedAsRead().set(event.isEnabled)

            is TrackersEvent.AutoSyncToggled -> preferences.autoSyncProgressFromTrackers().set(event.isEnabled)

            is TrackersEvent.LoginClicked -> login(event.syncId)

            is TrackersEvent.CredentialsSubmitted -> dialog?.let { submit(it.syncId, event) }

            TrackersEvent.LogoutConfirmed -> (dialog as? TrackersDialog.Logout)?.let { logout(it.syncId) }

            is TrackersEvent.EnhancedToggled -> toggleEnhanced(event.syncId)

            TrackersEvent.ScoringUpdateClicked -> updateScoring()

            // The reducer already applied these.
            is TrackersEvent.LogoutClicked,
            TrackersEvent.AuthUrlOpened,
            TrackersEvent.DialogDismissed,
            TrackersEvent.MessageShown,
            -> Unit
        }
    }

    private fun login(syncId: Int) {
        val service = catalog.service(syncId) ?: return

        when (service) {
            is OAuthTracker -> startBrowserLogin(service)
            is EnhancedTrackService -> toggleEnhanced(syncId)
            else -> _state.update { it.copy(dialog = TrackersDialog.Credentials(syncId)) }
        }
    }

    private fun startBrowserLogin(service: TrackService) {
        val url =
            try {
                sessions.start(service.id)
            } catch (e: TrackerException.NotConfigured) {
                _state.update { it.copy(message = TrackersMessage.Failed(service.name, e.toTrackingError())) }
                null
            }

        url?.let { address -> _state.update { it.copy(authUrl = address) } }
    }

    private fun submit(
        syncId: Int,
        event: TrackersEvent.CredentialsSubmitted,
    ) {
        val service = catalog.service(syncId) ?: return

        viewModelScope.launch {
            busy = busy + syncId
            refresh()

            val message =
                try {
                    withContext(ioDispatcher) {
                        service.login(username = event.username.trim(), password = event.password)
                    }

                    TrackersMessage.LoggedIn(service.name)
                } catch (e: IOException) {
                    TrackersMessage.Failed(service.name, e.toTrackingError())
                }

            busy = busy - syncId
            // J2K keeps the dialog open after a failed login so the user can fix the password.
            _state.update { state ->
                state.copy(
                    dialog = if (message is TrackersMessage.LoggedIn) null else state.dialog,
                    message = message,
                )
            }

            refresh()
        }
    }

    private fun logout(syncId: Int) {
        catalog.service(syncId)?.logout()
        refresh()
    }

    private fun toggleEnhanced(syncId: Int) {
        val service = catalog.service(syncId) ?: return
        val enhanced = service as? EnhancedTrackService ?: return

        if (service.isLogged) service.logout() else enhanced.loginNoop()
        refresh()
    }

    private fun updateScoring() {
        val anilist = catalog.service(TrackerIds.ANILIST) as? Anilist ?: return

        viewModelScope.launch {
            _state.update { it.copy(isScoringUpdating = true) }

            val message =
                try {
                    withContext(ioDispatcher) { anilist.updateScoreType() }
                    TrackersMessage.ScoringUpdated
                } catch (_: IOException) {
                    TrackersMessage.ScoringFailed
                }

            _state.update { it.copy(isScoringUpdating = false, message = message) }
        }
    }

    private fun onLoginStatuses(statuses: Map<Int, TrackerLoginStatus>) {
        statuses.forEach { (syncId, status) ->
            val name = catalog.service(syncId)?.name.orEmpty()
            val message =
                when (status) {
                    TrackerLoginStatus.Done -> TrackersMessage.LoggedIn(name)
                    is TrackerLoginStatus.Failed -> TrackersMessage.Failed(name, status.error)
                    TrackerLoginStatus.Waiting, TrackerLoginStatus.Finishing -> null
                }

            if (message != null) {
                sessions.acknowledge(syncId)
                _state.update { it.copy(message = message) }
            }
        }

        busy = statuses.filterValues { it == TrackerLoginStatus.Finishing }.keys
        refresh()
    }

    private fun refresh() {
        val installed = catalog.sources.installedClassNames()
        val isInstalled = { service: TrackService ->
            service is EnhancedTrackService && service.acceptedSources.any { it in installed }
        }

        _state.update { state ->
            state.copy(
                services = catalog.services.filter { it !is EnhancedTrackService }.map(::account),
                enhanced = catalog.services.filter(isInstalled).map(::account),
            )
        }
    }

    private fun account(service: TrackService): TrackerAccount =
        TrackerAccount(
            syncId = service.id,
            name = service.name,
            loginKind =
                when (service) {
                    is EnhancedTrackService -> TrackerLoginKind.ENHANCED
                    is OAuthTracker -> TrackerLoginKind.BROWSER
                    else -> TrackerLoginKind.CREDENTIALS
                },
            isLogged = service.isLogged,
            username = if (service.isLogged) service.username else "",
            isBusy = service.id in busy,
            isEmailLogin = service.id == TrackerIds.KITSU,
        )

    private fun progress(): TrackingProgressSettings =
        TrackingProgressSettings(
            isUpdatedAfterReading = preferences.autoUpdateTrack().get(),
            isUpdatedWhenMarkedRead = preferences.trackMarkedAsRead().get(),
            isAutoSyncedFromTrackers = preferences.autoSyncProgressFromTrackers().get(),
        )
}
