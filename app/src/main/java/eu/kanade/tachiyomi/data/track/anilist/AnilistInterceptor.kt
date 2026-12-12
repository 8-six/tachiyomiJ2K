package eu.kanade.tachiyomi.data.track.anilist

import okhttp3.Interceptor
import okhttp3.Response

class AnilistInterceptor(
    private val anilist: Anilist,
    private var token: String?,
) : Interceptor {
    /**
     * OAuth object used for authenticated requests.
     *
     * Anilist returns the date without milliseconds. We fix that and make the token expire 1 minute
     * before its original expiration date.
     */
    private var oauth: OAuth? = null
        set(value) {
            field = value?.copy(expires = value.expires * 1000 - 60 * 1000)
        }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        if (token.isNullOrEmpty()) {
            // 8SIX: read-only public calls (search, details) also work without a login, for syncing details and suggestions
            return chain.proceed(originalRequest)
        }
        if (oauth == null) {
            oauth = anilist.loadOAuth()
        }
        // Throw on null auth (a stored token that can't be read), before using it.
        val currAuth = oauth ?: throw Exception("No authentication token")

        // Refresh access token if expired.
        if (currAuth.isExpired()) {
            anilist.logout()
            throw Exception("Token expired")
        }

        // Add the authorization header to the original request.
        val authRequest =
            originalRequest
                .newBuilder()
                .addHeader("Authorization", "Bearer ${currAuth.access_token}")
                .build()

        return chain.proceed(authRequest)
    }

    /**
     * Called when the user authenticates with Anilist for the first time. Sets the refresh token
     * and the oauth object.
     */
    fun setAuth(oauth: OAuth?) {
        token = oauth?.access_token
        this.oauth = oauth
        anilist.saveOAuth(oauth)
    }
}
