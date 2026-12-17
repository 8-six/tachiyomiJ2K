package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackStore
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker

/** A browser login tracker: the redirect carries the request's state, as the real ones check. */
internal class FakeOAuthTracker(
    id: Int,
    store: TrackStore,
    override val redirectUri: String = "tachiyomij2k://fake-auth",
    private val isConfigured: Boolean = true,
) : FakeTracker(id = id, store = store, name = "Browser $id"),
    OAuthTracker {
    override fun authorizationUrl(request: OAuthRequest): String {
        if (!isConfigured) throw TrackerException.NotConfigured(id)

        return "https://auth.test/authorize?state=${request.state}"
    }

    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        if (!redirect.contains("state=${request.state}")) throw TrackerException.OAuthFailed(id, "state")

        logIn()
    }
}
