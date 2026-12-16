package eu.kanade.tachiyomi.core.track.oauth

/** A tracker that logs in in the browser. The login route opens [authorizationUrl] and passes the redirect back. */
interface OAuthTracker {
    /** The address the tracker redirects to, which the app's deep link catches. */
    val redirectUri: String

    fun authorizationUrl(request: OAuthRequest): String

    /** Finishes the login with the [redirect] the browser came back with, checked against [request]. */
    suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    )
}
