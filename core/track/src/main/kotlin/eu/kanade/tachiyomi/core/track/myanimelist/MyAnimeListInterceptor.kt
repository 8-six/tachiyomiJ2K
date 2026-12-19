package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * Signs MyAnimeList requests with the user's token, refreshing it first when it has expired. Logged
 * out, it sends the app's client id instead, which MyAnimeList's public read-only calls accept.
 *
 * Runs on OkHttp's threads; the refresh holds a lock so that concurrent calls refresh only once.
 */
internal class MyAnimeListInterceptor(
    private val credentials: TrackCredentials,
    private val tokenUrl: HttpUrl,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var token: String? = credentials.password(TrackerIds.MYANIMELIST)

    @Volatile
    private var oauth: MyAnimeListOAuth? = null

    @Suppress("MissingUseCall") // The response is the interceptor's result: the call that made it closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()

        if (token.isNullOrEmpty()) {
            builder.header(name = CLIENT_ID_HEADER, value = MyAnimeListApi.CLIENT_ID)
        } else {
            builder.addHeader(name = AUTHORIZATION_HEADER, value = "Bearer ${currentOAuth(chain).accessToken}")
        }

        return chain.proceed(builder.build())
    }

    /** Uses [oauth] from now on and stores it, or forgets the token when it is null. */
    fun setAuth(oauth: MyAnimeListOAuth?) {
        synchronized(lock) {
            token = oauth?.accessToken
            this.oauth = oauth

            if (oauth != null) {
                credentials.saveToken(syncId = TrackerIds.MYANIMELIST, token = TrackJson.encodeToString(oauth))
            }
        }
    }

    private fun currentOAuth(chain: Interceptor.Chain): MyAnimeListOAuth =
        synchronized(lock) {
            val stored = oauth ?: loadOAuth() ?: throw TrackerException.Unauthorized(TrackerIds.MYANIMELIST)

            if (stored.isExpired()) {
                refresh(chain = chain, oauth = stored).also(::setAuth)
            } else {
                stored.also { oauth = it }
            }
        }

    private fun loadOAuth(): MyAnimeListOAuth? =
        try {
            TrackJson.decodeFromString<MyAnimeListOAuth>(credentials.token(TrackerIds.MYANIMELIST))
        } catch (_: IllegalArgumentException) {
            null
        }

    @Suppress("MissingUseCall") // A success is closed by parseAs, a failure right here.
    private fun refresh(
        chain: Interceptor.Chain,
        oauth: MyAnimeListOAuth,
    ): MyAnimeListOAuth {
        val body =
            FormBody
                .Builder()
                .add(name = "client_id", value = MyAnimeListApi.CLIENT_ID)
                .add(name = "refresh_token", value = oauth.refreshToken)
                .add(name = "grant_type", value = "refresh_token")
                .build()
        // This request doesn't come back through the interceptor, so it carries its own header.
        val request =
            Request
                .Builder()
                .url(tokenUrl)
                .header(name = AUTHORIZATION_HEADER, value = "Bearer ${oauth.accessToken}")
                .post(body)
                .build()
        val response = chain.proceed(request)

        if (!response.isSuccessful) {
            response.close()

            // MyAnimeList refuses a revoked or expired refresh token with 400 or 401: only a new login helps.
            throw if (response.code == HTTP_BAD_REQUEST || response.code == HTTP_UNAUTHORIZED) {
                TrackerException.Unauthorized(TrackerIds.MYANIMELIST)
            } else {
                TrackerException.Http(syncId = TrackerIds.MYANIMELIST, code = response.code)
            }
        }

        return response.parseAs<MyAnimeListOAuth>(TrackerIds.MYANIMELIST)
    }

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
        const val CLIENT_ID_HEADER = "X-MAL-CLIENT-ID"
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_UNAUTHORIZED = 401
    }
}
