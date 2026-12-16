package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.time.Clock

/**
 * Signs MangaBaka requests with the user's token, refreshing it first when it expires within the
 * minute. Logged out, requests go out unsigned: the series calls are public. A refresh MangaBaka
 * refuses keeps the old token, as in J2K, so the call itself then fails as it will.
 *
 * Runs on OkHttp's threads; the refresh holds a lock so that concurrent calls refresh only once.
 */
internal class MangaBakaInterceptor(
    private val credentials: TrackCredentials,
    private val refreshRequest: (refreshToken: String) -> Request,
    private val clock: Clock,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var oauth: MangaBakaOAuth? = null

    @Suppress("MissingUseCall") // An interceptor hands the response on; its caller closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val currentAuth = currentOAuth(chain) ?: return chain.proceed(originalRequest)
        val authRequest =
            originalRequest
                .newBuilder()
                .addHeader(name = AUTHORIZATION_HEADER, value = "Bearer ${currentAuth.accessToken}")
                .build()

        return chain.proceed(authRequest)
    }

    /** Uses [oauth] from now on and stores it, or forgets the token when it is null. */
    fun setAuth(oauth: MangaBakaOAuth?) {
        synchronized(lock) {
            this.oauth = oauth

            if (oauth != null) {
                credentials.saveToken(syncId = TrackerIds.MANGABAKA, token = TrackJson.encodeToString(oauth))
            }
        }
    }

    private fun currentOAuth(chain: Interceptor.Chain): MangaBakaOAuth? =
        synchronized(lock) {
            val stored = oauth ?: loadOAuth()?.also { oauth = it }

            if (stored != null && stored.isExpired(clock.millis() / MILLIS_PER_SECOND)) {
                refresh(chain = chain, oauth = stored)?.also(::setAuth) ?: stored
            } else {
                stored
            }
        }

    private fun loadOAuth(): MangaBakaOAuth? =
        try {
            TrackJson.decodeFromString<MangaBakaOAuth>(credentials.token(TrackerIds.MANGABAKA))
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException: a token that can't be read is no login, as in J2K.
            null
        }

    // The new token, or null when MangaBaka refused the refresh.
    @Suppress("MissingUseCall") // A success is closed by parseAs, a failure right here.
    private fun refresh(
        chain: Interceptor.Chain,
        oauth: MangaBakaOAuth,
    ): MangaBakaOAuth? {
        val response = chain.proceed(refreshRequest(oauth.refreshToken))

        if (!response.isSuccessful) {
            response.close()

            return null
        }

        return response.parseAs<MangaBakaOAuth>(TrackerIds.MANGABAKA)
    }

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
        const val MILLIS_PER_SECOND = 1000L
    }
}
