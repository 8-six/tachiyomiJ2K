@file:Suppress("MissingUseCall") // OkHttp owns the response an interceptor returns.

package eu.kanade.tachiyomi.network.interceptor

import okhttp3.Interceptor
import okhttp3.Response

private const val USER_AGENT = "User-Agent"

class UserAgentInterceptor(
    private val defaultUserAgentProvider: () -> String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        if (!originalRequest.header(USER_AGENT).isNullOrEmpty()) {
            return chain.proceed(originalRequest)
        }

        val newRequest =
            originalRequest
                .newBuilder()
                .removeHeader(USER_AGENT)
                .addHeader(name = USER_AGENT, value = defaultUserAgentProvider())
                .build()

        return chain.proceed(newRequest)
    }
}
