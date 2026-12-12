package eu.kanade.tachiyomi.data.track.mangaupdates

import okhttp3.Interceptor
import okhttp3.Response

class MangaUpdatesInterceptor(
    mangaUpdates: MangaUpdates,
) : Interceptor {
    private var token: String? = mangaUpdates.restoreSession()

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // 8SIX: read-only public calls (search, details) also work without a login, for syncing details and suggestions
        val token = token ?: return chain.proceed(originalRequest)

        // Add the authorization header to the original request.
        val authRequest =
            originalRequest
                .newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()

        return chain.proceed(authRequest)
    }

    fun newAuth(token: String?) {
        this.token = token
    }
}
