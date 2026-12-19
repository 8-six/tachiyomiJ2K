package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import okhttp3.Interceptor
import okhttp3.Response
import java.time.Clock

/**
 * Signs AniList requests with the stored token. Without a login, requests go out unsigned, as J2K's
 * public calls do. An unreadable or expired token logs out and fails the request as
 * [TrackerException.Unauthorized]: AniList's implicit grant has no refresh token.
 */
class AnilistInterceptor(
    private val credentials: TrackCredentials,
    private val clock: Clock,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var token: String = credentials.password(TrackerIds.ANILIST)

    @Volatile
    private var oauth: AnilistOAuth? = null

    @Suppress("MissingUseCall") // An interceptor hands the response on; its caller closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        if (token.isEmpty()) {
            return chain.proceed(originalRequest)
        }

        val currentAuth = oauth ?: loadOAuth() ?: throw TrackerException.Unauthorized(TrackerIds.ANILIST)

        if (currentAuth.isExpired(clock.millis())) {
            credentials.clear(TrackerIds.ANILIST)
            setAuth(null)

            throw TrackerException.Unauthorized(TrackerIds.ANILIST)
        }

        val authRequest =
            originalRequest
                .newBuilder()
                .header(name = "Authorization", value = "Bearer ${currentAuth.accessToken}")
                .build()

        return chain.proceed(authRequest)
    }

    /** Uses [oauth] from now on and stores it, or forgets the token when it is null. */
    fun setAuth(oauth: AnilistOAuth?) {
        synchronized(lock) {
            token = oauth?.accessToken.orEmpty()
            this.oauth = oauth

            if (oauth != null) {
                credentials.saveToken(syncId = TrackerIds.ANILIST, token = TrackJson.encodeToString(oauth))
            }
        }
    }

    private fun loadOAuth(): AnilistOAuth? =
        synchronized(lock) {
            oauth ?: decode(credentials.token(TrackerIds.ANILIST))?.also { oauth = it }
        }

    private fun decode(json: String): AnilistOAuth? =
        try {
            TrackJson.decodeFromString<AnilistOAuth>(json)
        } catch (_: IllegalArgumentException) {
            // Includes SerializationException: a token that can't be read is no login, as in J2K.
            null
        }
}
