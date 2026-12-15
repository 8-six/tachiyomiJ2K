@file:Suppress("MissingUseCall") // OkHttp owns the cache and closes it together with the client.

package eu.kanade.tachiyomi.network

import android.content.Context
import eu.kanade.tachiyomi.network.interceptor.CloudflareInterceptor
import eu.kanade.tachiyomi.network.interceptor.FlareSolverrInterceptor
import eu.kanade.tachiyomi.network.interceptor.UncaughtExceptionInterceptor
import eu.kanade.tachiyomi.network.interceptor.UserAgentInterceptor
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AndroidNetworkHelper(
    context: Context,
    private val config: NetworkConfig,
    challengeSolver: ChallengeSolver,
) : NetworkHelper(context) {
    private val androidCookieJar = AndroidCookieJar()

    override val cookieJar: AndroidCookieJar
        get() = androidCookieJar

    override val defaultUserAgent: String
        get() =
            config.defaultUserAgent
                .map { if (it.isHeaderValueChar()) it else ' ' }
                .joinToString(separator = "")
                .trim()

    private val userAgentInterceptor by lazy { UserAgentInterceptor(::defaultUserAgent) }

    private val cloudflareInterceptor by lazy { CloudflareInterceptor(androidCookieJar, challengeSolver) }

    private val flareSolverrInterceptor by lazy {
        FlareSolverrInterceptor(
            cookieManager = androidCookieJar,
            enabled = { config.isFlareSolverrEnabled && config.flareSolverrUrl.isNotBlank() },
            serverUrl = { config.flareSolverrUrl },
            timeoutSeconds = { config.flareSolverrTimeoutSeconds },
        )
    }

    private val baseClientBuilder: OkHttpClient.Builder
        get() {
            val builder =
                OkHttpClient
                    .Builder()
                    .cookieJar(androidCookieJar)
                    .connectTimeout(config.connectTimeoutSeconds.toLong(), TimeUnit.SECONDS)
                    .readTimeout(config.readTimeoutSeconds.toLong(), TimeUnit.SECONDS)
                    .callTimeout(config.callTimeoutSeconds.toLong(), TimeUnit.SECONDS)
                    .addInterceptor(UncaughtExceptionInterceptor())
                    .addInterceptor(userAgentInterceptor)

            builder.applyDohProvider(config.dohProvider)

            return builder
        }

    override val client: OkHttpClient by lazy {
        baseClientBuilder
            .cache(Cache(config.cacheDirectory(context), config.cacheSizeBytes))
            .addInterceptor(cloudflareInterceptor)
            .addInterceptor(flareSolverrInterceptor)
            .build()
    }

    @Deprecated("The regular client handles Cloudflare by default")
    @Suppress("OVERRIDE_DEPRECATION") // The ABI marks cloudflareClient deprecated and extensions still read it.
    override val cloudflareClient: OkHttpClient
        get() = client
}
