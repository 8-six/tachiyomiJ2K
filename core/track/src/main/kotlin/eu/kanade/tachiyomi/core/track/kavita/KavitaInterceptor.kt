package eu.kanade.tachiyomi.core.track.kavita

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the JWT of the Kavita server a request goes to, and the app's [userAgent], as J2K's `KavitaInterceptor`. The
 * JWTs are fetched once, by the first request, with [loadOAuth]; only one request at a time fetches them.
 *
 * Runs on OkHttp's threads.
 */
internal class KavitaInterceptor(
    private val userAgent: String,
    private val loadOAuth: (chain: Interceptor.Chain) -> OAuth,
) : Interceptor {
    private val lock = Any()

    @Volatile
    private var authentications: OAuth? = null

    @Suppress("MissingUseCall") // The response is the interceptor's result: the call that made it closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val jwtToken = authentications(chain).getToken(KavitaApi.getApiFromUrl(originalRequest.url.toString()))
        val builder = originalRequest.newBuilder().header(name = USER_AGENT_HEADER, value = userAgent)

        // J2K sent "Bearer null" for a server without a token; Kavita refuses both the same way.
        if (jwtToken != null) {
            builder.addHeader(name = AUTHORIZATION_HEADER, value = "Bearer $jwtToken")
        }

        return chain.proceed(builder.build())
    }

    /** Forgets the JWTs, so the next request fetches them again from the sources' current settings. */
    fun reset() {
        synchronized(lock) {
            authentications = null
        }
    }

    // Another request may have fetched them while this one waited.
    private fun authentications(chain: Interceptor.Chain): OAuth =
        authentications ?: synchronized(lock) {
            authentications ?: loadOAuth(chain).also { authentications = it }
        }

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
        const val USER_AGENT_HEADER = "User-Agent"
    }
}
