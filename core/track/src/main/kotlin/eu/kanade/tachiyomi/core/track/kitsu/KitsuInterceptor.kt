package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.bodyText
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Signs Kitsu's API calls with the stored token and refreshes it first when it is about to expire,
 * as J2K's `KitsuInterceptor`. Runs on OkHttp's threads; one refresh runs at a time.
 */
internal class KitsuInterceptor(
    restoreToken: () -> KitsuOAuth?,
    private val saveToken: (KitsuOAuth?) -> Unit,
    private val refreshTokenRequest: (refreshToken: String) -> Request?,
) : Interceptor {
    @Volatile
    private var oauth: KitsuOAuth? = restoreToken()

    private val lock = Any()

    override fun intercept(chain: Interceptor.Chain): Response {
        val current = oauth ?: throw TrackerException.Unauthorized(SYNC_ID)
        val auth = if (current.isExpired()) refreshed(chain = chain, expired = current) else current

        val authRequest =
            chain
                .request()
                .newBuilder()
                .addHeader(name = "Authorization", value = "Bearer ${auth.accessToken}")
                .header(name = "Accept", value = API_CONTENT_TYPE)
                .header(name = "Content-Type", value = API_CONTENT_TYPE)
                .build()

        @Suppress("MissingUseCall") // The response goes back to OkHttp, which closes it.
        return chain.proceed(authRequest)
    }

    /** Replaces the token, null when logged out, and stores it. */
    fun newAuth(oauth: KitsuOAuth?) {
        synchronized(lock) {
            this.oauth = oauth
            saveToken(oauth)
        }
    }

    // When the token can't be refreshed the call goes on with the expired one, as in J2K, and Kitsu decides.
    private fun refreshed(
        chain: Interceptor.Chain,
        expired: KitsuOAuth,
    ): KitsuOAuth =
        synchronized(lock) {
            val latest = oauth ?: throw TrackerException.Unauthorized(SYNC_ID)
            val refreshToken = latest.refreshToken
            val request = refreshToken?.let(refreshTokenRequest)

            when {
                // Another call refreshed it while this one waited.
                latest !== expired && !latest.isExpired() -> {
                    latest
                }

                request == null -> {
                    latest
                }

                else -> {
                    val fresh =
                        chain.proceed(request).use { response ->
                            if (response.isSuccessful) decode(response.bodyText(SYNC_ID)) else null
                        }

                    fresh?.also { newAuth(it) } ?: latest
                }
            }
        }

    private fun decode(text: String): KitsuOAuth =
        try {
            TrackJson.decodeFromString<KitsuOAuth>(text)
        } catch (error: IllegalArgumentException) {
            throw TrackerException.InvalidResponse(SYNC_ID, error)
        }

    companion object {
        private const val SYNC_ID = TrackerIds.KITSU

        private const val API_CONTENT_TYPE = "application/vnd.api+json"
    }
}
