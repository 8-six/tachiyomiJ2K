package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Signs Shikimori's API requests with the stored token, refreshing it first when it is expired, as
 * J2K's `ShikimoriInterceptor`. Runs on OkHttp's threads; one refresh runs at a time.
 */
internal class ShikimoriInterceptor(
    private val credentials: TrackCredentials,
    private val userAgent: String,
    private val clock: () -> Long,
    private val refreshRequest: (refreshToken: String) -> Request,
) : Interceptor {
    private val refreshLock = Any()

    @Volatile
    private var oauth: ShikimoriOAuth? = restoreToken()

    override fun intercept(chain: Interceptor.Chain): Response {
        val current = currentAuth(chain)

        val authRequest =
            chain
                .request()
                .newBuilder()
                .addHeader(name = "Authorization", value = "Bearer ${current.accessToken}")
                .header(name = "User-Agent", value = userAgent)
                .build()

        @Suppress("MissingUseCall") // The response goes back up OkHttp's chain, which hands it to the caller.
        return chain.proceed(authRequest)
    }

    /** Uses [oauth] from now on and stores it; null forgets it here, and logout clears the stored one. */
    fun newAuth(oauth: ShikimoriOAuth?) {
        this.oauth = oauth

        if (oauth != null) {
            credentials.saveToken(syncId = TrackerIds.SHIKIMORI, token = TrackJson.encodeToString(oauth))
        }
    }

    private fun currentAuth(chain: Interceptor.Chain): ShikimoriOAuth {
        val current = oauth ?: throw TrackerException.Unauthorized(TrackerIds.SHIKIMORI)

        return if (current.isExpired(clock())) synchronized(refreshLock) { latestAuth(chain) } else current
    }

    private fun latestAuth(chain: Interceptor.Chain): ShikimoriOAuth {
        // Another request may have refreshed the token while this one waited for the lock.
        val latest = oauth ?: throw TrackerException.Unauthorized(TrackerIds.SHIKIMORI)

        return if (latest.isExpired(clock())) refreshedAuth(chain = chain, expired = latest) else latest
    }

    private fun refreshedAuth(
        chain: Interceptor.Chain,
        expired: ShikimoriOAuth,
    ): ShikimoriOAuth {
        // J2K fails on a missing refresh token too; here it means logging in again.
        val refreshToken = expired.refreshToken ?: throw TrackerException.Unauthorized(TrackerIds.SHIKIMORI)

        return chain.proceed(refreshRequest(refreshToken)).use { response ->
            if (response.isSuccessful) {
                response.parseAs<ShikimoriOAuth>(TrackerIds.SHIKIMORI).also(::newAuth)
            } else {
                // As in J2K, the request goes on with the old token, and the tracker's answer tells the rest.
                expired
            }
        }
    }

    private fun restoreToken(): ShikimoriOAuth? {
        val stored = credentials.token(TrackerIds.SHIKIMORI)

        return try {
            stored.takeIf { it.isNotEmpty() }?.let { TrackJson.decodeFromString<ShikimoriOAuth>(it) }
        } catch (_: IllegalArgumentException) {
            // As in J2K, a token that can't be read is no token.
            null
        }
    }
}
