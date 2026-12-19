package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Adds the access token to the requests to ComicK and gets a new one first when it expired, as J2K's
 * `ComicKInterceptor`. Only one request at a time refreshes, as ComicK replaces a refresh token when it is used.
 * Logged out, requests go without a token: the read-only calls (search, lookup) work without an account.
 *
 * Runs on OkHttp's threads.
 */
internal class ComicKInterceptor(
    private val credentials: TrackCredentials,
    private val refreshTokenRequest: (refreshToken: String) -> Request,
    private val onSessionExpired: () -> Unit,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var oauth: ComickOAuth? = restoreToken()

    @Suppress("MissingUseCall") // The response is the interceptor's result: the call that made it closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val current = oauth ?: return chain.proceed(originalRequest)
        val auth = if (current.isExpired()) refreshed(chain) else current

        return chain.proceed(
            originalRequest
                .newBuilder()
                .addHeader(name = AUTHORIZATION_HEADER, value = "Bearer ${auth.accessToken}")
                .build(),
        )
    }

    /** Uses [oauth] from now on and stores it, or forgets the token when it is null. */
    fun setAuth(oauth: ComickOAuth?) {
        synchronized(lock) {
            this.oauth = oauth

            // Logging out clears the stored token; J2K wrote the text "null" there instead.
            if (oauth != null) {
                credentials.saveToken(syncId = SYNC_ID, token = TrackJson.encodeToString(oauth))
            }
        }
    }

    private fun restoreToken(): ComickOAuth? =
        try {
            TrackJson.decodeFromString<ComickOAuth>(credentials.token(SYNC_ID))
        } catch (_: IllegalArgumentException) {
            null
        }

    // Another request may have refreshed it, or logged out, while this one waited.
    private fun refreshed(chain: Interceptor.Chain): ComickOAuth =
        synchronized(lock) {
            val latest = oauth ?: throw TrackerException.Unauthorized(SYNC_ID)

            if (latest.isExpired()) refresh(chain = chain, refreshToken = latest.refreshToken) else latest
        }

    @Suppress("MissingUseCall") // A success is closed by parseAs, a failure right here.
    private fun refresh(
        chain: Interceptor.Chain,
        refreshToken: String?,
    ): ComickOAuth {
        if (refreshToken.isNullOrBlank()) {
            onSessionExpired()

            throw TrackerException.Unauthorized(SYNC_ID)
        }

        val response = chain.proceed(refreshTokenRequest(refreshToken))

        if (!response.isSuccessful) {
            response.close()

            // A refused refresh token (offline access turned off or revoked) needs a new login, as in J2K. J2K
            // logged out on any failure; a server error is only that, and the token may still work after it.
            throw if (response.code == HTTP_BAD_REQUEST || response.code == HTTP_UNAUTHORIZED) {
                onSessionExpired()
                TrackerException.Unauthorized(SYNC_ID)
            } else {
                TrackerException.Http(syncId = SYNC_ID, code = response.code)
            }
        }

        return response.parseAs<ComickOAuth>(SYNC_ID).also(::setAuth)
    }

    private companion object {
        const val SYNC_ID = TrackerIds.COMICK
        const val AUTHORIZATION_HEADER = "Authorization"
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_UNAUTHORIZED = 401
    }
}
