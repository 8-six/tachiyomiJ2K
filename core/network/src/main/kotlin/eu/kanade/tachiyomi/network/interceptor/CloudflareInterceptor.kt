@file:Suppress("MissingUseCall") // OkHttp owns the response an interceptor returns.

package eu.kanade.tachiyomi.network.interceptor

import eu.kanade.tachiyomi.network.AndroidCookieJar
import eu.kanade.tachiyomi.network.CLOUDFLARE_COOKIE_NAME
import eu.kanade.tachiyomi.network.ChallengeSolver
import eu.kanade.tachiyomi.network.CloudflareChallengeException
import eu.kanade.tachiyomi.network.isCloudflareChallenge
import okhttp3.Interceptor
import okhttp3.Response

class CloudflareInterceptor(
    private val cookieManager: AndroidCookieJar,
    private val challengeSolver: ChallengeSolver,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (!isCloudflareChallenge(response)) {
            return response
        }

        response.close()
        cookieManager.remove(request.url, listOf(CLOUDFLARE_COOKIE_NAME), 0)
        val oldCookie = cookieManager.get(request.url).firstOrNull { it.name == CLOUDFLARE_COOKIE_NAME }

        if (!challengeSolver.solve(request, oldCookie)) {
            throw CloudflareChallengeException()
        }

        return chain.proceed(request)
    }
}
