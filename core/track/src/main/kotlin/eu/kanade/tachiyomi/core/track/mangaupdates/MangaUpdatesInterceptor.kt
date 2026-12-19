package eu.kanade.tachiyomi.core.track.mangaupdates

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Signs MangaUpdates' calls with the session token. While logged out the calls go out unsigned, so
 * the public reads still work, as in J2K.
 */
class MangaUpdatesInterceptor(
    initialToken: String?,
) : Interceptor {
    // Read on OkHttp's threads, written by login and logout.
    @Volatile
    private var token: String? = initialToken

    @Suppress("MissingUseCall") // An interceptor hands the response on open; its caller closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val token = token ?: return chain.proceed(originalRequest)

        val authRequest =
            originalRequest
                .newBuilder()
                .header(name = "Authorization", value = "Bearer $token")
                .build()

        return chain.proceed(authRequest)
    }

    /** Signs the next calls with [token], or with nothing when it is null. */
    fun newAuth(token: String?) {
        this.token = token
    }
}
