package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.dto.HKAuthTokenInfo
import eu.kanade.tachiyomi.core.track.hikka.dto.HKOAuth
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Signs Hikka's calls with the stored token, as J2K's `HikkaInterceptor`. Hikka has no refresh token:
 * an authenticated call extends the token, so a token near its expiry is renewed by calling
 * `/user/me` and then reading its new expiry from `/auth/token/info`. A refused renewal logs out
 * through [onExpired].
 *
 * Runs on OkHttp's threads; the renewal holds a lock so that concurrent calls renew only once.
 */
internal class HikkaInterceptor(
    private val credentials: TrackCredentials,
    private val apiUrl: HttpUrl,
    private val onExpired: () -> Unit,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var oauth: HKOAuth? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val auth = currentOAuth(chain)
        val authRequest =
            chain
                .request()
                .newBuilder()
                .addHeader(name = AUTH_HEADER, value = auth.accessToken)
                .addHeader(name = "accept", value = "application/json")
                .build()

        @Suppress("MissingUseCall") // The response goes back to OkHttp, which closes it.
        return chain.proceed(authRequest)
    }

    /** Uses [oauth] from now on and stores it, or forgets the token when it is null. */
    fun setAuth(oauth: HKOAuth?) {
        synchronized(lock) {
            this.oauth = oauth

            if (oauth != null) {
                credentials.saveToken(syncId = SYNC_ID, token = TrackJson.encodeToString(HKOAuth.serializer(), oauth))
            }
        }
    }

    private fun currentOAuth(chain: Interceptor.Chain): HKOAuth =
        synchronized(lock) {
            val stored = oauth ?: loadOAuth() ?: throw TrackerException.Unauthorized(SYNC_ID)

            if (stored.isExpired()) renew(chain = chain, oauth = stored).also(::setAuth) else stored.also { oauth = it }
        }

    // A token that no longer decodes is no token, as in J2K; the user logs in again.
    private fun loadOAuth(): HKOAuth? =
        try {
            TrackJson.decodeFromString(HKOAuth.serializer(), credentials.token(SYNC_ID))
        } catch (_: IllegalArgumentException) {
            null
        }

    @Suppress("MissingUseCall") // Failures are closed here, the token info by parseAs.
    private fun renew(
        chain: Interceptor.Chain,
        oauth: HKOAuth,
    ): HKOAuth {
        val touch = chain.proceed(signedGet(path = "user/me", accessToken = oauth.accessToken))

        touch.close()

        if (!touch.isSuccessful) {
            onExpired()

            throw TrackerException.Unauthorized(SYNC_ID)
        }

        val info = chain.proceed(signedGet(path = "auth/token/info", accessToken = oauth.accessToken))

        if (!info.isSuccessful) {
            info.close()

            throw TrackerException.Http(syncId = SYNC_ID, code = info.code)
        }

        val tokenInfo = info.parseAs<HKAuthTokenInfo>(SYNC_ID)

        return HKOAuth(accessToken = oauth.accessToken, expiration = tokenInfo.expiration, created = tokenInfo.created)
    }

    // These requests don't come back through the interceptor, so they carry their own header.
    private fun signedGet(
        path: String,
        accessToken: String,
    ): Request =
        Request
            .Builder()
            .url(apiUrl.newBuilder().addPathSegments(path).build())
            .header(name = AUTH_HEADER, value = accessToken)
            .build()

    companion object {
        const val AUTH_HEADER = "auth"

        private const val SYNC_ID = TrackerIds.HIKKA
    }
}
