package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Signs Bangumi's requests with the stored token and the app's [userAgent], refreshing the token
 * first when it is about to expire.
 *
 * Runs on OkHttp's threads: the token is volatile, and a refresh holds the lock so that concurrent
 * calls refresh it once.
 */
class BangumiInterceptor(
    private val bangumi: Bangumi,
    private val userAgent: String,
    private val refreshRequest: (refreshToken: String) -> Request,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var oauth: OAuth? = bangumi.restoreToken()

    @Suppress("MissingUseCall") // The response goes back to OkHttp, which closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val current = oauth ?: throw TrackerException.Unauthorized(TrackerIds.BANGUMI)
        val auth = if (current.isExpired()) refresh(chain) else current

        val authRequest =
            chain
                .request()
                .newBuilder()
                .header(name = "User-Agent", value = userAgent)
                .header(name = "Authorization", value = "Bearer ${auth.accessToken}")
                .build()

        return chain.proceed(authRequest)
    }

    /** Keeps [oauth] as the current token, dated now, and stores it; null forgets the token. */
    fun newAuth(oauth: OAuth?) {
        synchronized(lock) {
            val dated =
                oauth?.copy(
                    createdAt = System.currentTimeMillis() / OAuth.MILLIS_PER_SECOND,
                    userId = oauth.userId ?: this.oauth?.userId,
                )

            this.oauth = dated

            if (dated != null) bangumi.saveToken(dated)
        }
    }

    private fun refresh(chain: Interceptor.Chain): OAuth {
        synchronized(lock) {
            val latest = oauth ?: throw TrackerException.Unauthorized(TrackerIds.BANGUMI)
            val refreshToken = latest.refreshToken

            // Another call may have refreshed it meanwhile, and without a refresh token there's nothing to send.
            if (latest.isExpired() && refreshToken != null) {
                requestToken(chain = chain, refreshToken = refreshToken)?.let(::newAuth)
            }

            return oauth ?: latest
        }
    }

    // J2K goes on with the old token when the refresh is refused, and so does this.
    private fun requestToken(
        chain: Interceptor.Chain,
        refreshToken: String,
    ): OAuth? =
        chain.proceed(refreshRequest(refreshToken)).use { response ->
            if (response.isSuccessful) response.parseAs<OAuth>(TrackerIds.BANGUMI) else null
        }

    private fun OAuth.isExpired(): Boolean =
        System.currentTimeMillis() / OAuth.MILLIS_PER_SECOND > createdAt + expiresIn - REFRESH_MARGIN_SECONDS

    private companion object {
        // Refresh an hour before Bangumi expires the token.
        const val REFRESH_MARGIN_SECONDS = 3600L
    }
}
