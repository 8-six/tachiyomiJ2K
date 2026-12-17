package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.util.concurrent.ConcurrentHashMap

/**
 * The browser logins in progress. [start] keeps the request that the redirect must match, and [complete] takes the
 * redirect that the app's deep link caught. The request lives in memory only: a redirect that arrives after the
 * process was killed finds none and fails as [TrackingError.LOGIN_EXPIRED], so the user starts again.
 *
 * The token exchange runs in [scope], which outlives the screen that started the login.
 */
class TrackerLoginSessions(
    private val catalog: TrackerCatalog,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val requests = ConcurrentHashMap<Int, OAuthRequest>()
    private val _statuses = MutableStateFlow<Map<Int, TrackerLoginStatus>>(emptyMap())

    val statuses: StateFlow<Map<Int, TrackerLoginStatus>> = _statuses.asStateFlow()

    /**
     * The authorization address to open for the tracker [syncId], or null when it doesn't log in in the browser.
     * Throws [eu.kanade.tachiyomi.core.track.TrackerException.NotConfigured] when the build has no client for it.
     */
    fun start(syncId: Int): String? {
        val tracker = catalog.service(syncId) as? OAuthTracker ?: return null
        val request = OAuthRequest.create()
        val url = tracker.authorizationUrl(request)

        requests[syncId] = request
        setStatus(syncId, TrackerLoginStatus.Waiting)

        return url
    }

    /** Whether [redirect] goes to a tracker's redirect address. Its login then finishes in the background. */
    fun complete(redirect: String): Boolean {
        val service = catalog.services.firstOrNull { service -> service.isRedirectOf(redirect) } ?: return false
        val request = requests.remove(service.id)

        if (request == null) {
            setStatus(service.id, TrackerLoginStatus.Failed(TrackingError.LOGIN_EXPIRED))
        } else {
            setStatus(service.id, TrackerLoginStatus.Finishing)
            scope.launch { finish(service = service, redirect = redirect, request = request) }
        }

        return true
    }

    /** Forgets the outcome of the tracker [syncId]'s login once the user has seen it. */
    fun acknowledge(syncId: Int) {
        _statuses.update { statuses -> statuses - syncId }
    }

    private suspend fun finish(
        service: TrackService,
        redirect: String,
        request: OAuthRequest,
    ) {
        val status =
            try {
                withContext(ioDispatcher) { (service as OAuthTracker).completeLogin(redirect, request) }
                TrackerLoginStatus.Done
            } catch (e: IOException) {
                TrackerLoginStatus.Failed(e.toTrackingError())
            }

        setStatus(service.id, status)
    }

    private fun setStatus(
        syncId: Int,
        status: TrackerLoginStatus,
    ) {
        _statuses.update { statuses -> statuses + (syncId to status) }
    }

    private fun TrackService.isRedirectOf(redirect: String): Boolean {
        val target = (this as? OAuthTracker)?.let { tracker -> parse(tracker.redirectUri) }
        val uri = parse(redirect)

        return target != null &&
            uri != null &&
            uri.scheme.equals(target.scheme, ignoreCase = true) &&
            uri.host.orEmpty().equals(target.host.orEmpty(), ignoreCase = true) &&
            uri.path.orEmpty().trimEnd('/') == target.path.orEmpty().trimEnd('/')
    }

    private fun parse(address: String): URI? =
        try {
            URI(address)
        } catch (_: URISyntaxException) {
            null
        }
}
