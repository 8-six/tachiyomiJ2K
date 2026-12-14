@file:Suppress("MissingUseCall") // OkHttp owns the response an interceptor returns.

package eu.kanade.tachiyomi.network.interceptor

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * An OkHttp interceptor that handles given url host's rate limiting.
 *
 * This uses `java.util.concurrent` APIs and is the legacy method, kept
 * for compatibility reasons with existing extensions.
 *
 * Examples:
 *
 * httpUrl = "api.manga.com".toHttpUrlOrNull(), permits = 5, period = 1, unit = seconds
 * => 5 requests per second to api.manga.com
 * httpUrl = "imagecdn.manga.com".toHttpUrlOrNull(), permits = 10, period = 2, unit = minutes
 * => 10 requests per 2 minutes to imagecdn.manga.com
 *
 * @since extension-lib 1.3
 *
 * @param httpUrl {HttpUrl} The url host that this interceptor should handle. Will get url's host by
 * using HttpUrl.host()
 * @param permits {Int}   Number of requests allowed within a period of units.
 * @param period {Long}   The limiting duration. Defaults to 1.
 * @param unit {TimeUnit} The unit of time for the period. Defaults to seconds.
 */
@Deprecated("Use the version with kotlin.time APIs instead.")
fun OkHttpClient.Builder.rateLimitHost(
    httpUrl: HttpUrl,
    permits: Int,
    period: Long = 1,
    unit: TimeUnit = TimeUnit.SECONDS,
) = addInterceptor(
    SpecificHostRateLimitInterceptor(httpUrl = httpUrl, permits = permits, period = period, unit = unit),
)

/**
 * An OkHttp interceptor that handles given url host's rate limiting.
 *
 * Examples:
 *
 * httpUrl = "https://api.manga.com".toHttpUrlOrNull(), permits = 5, period = 1.seconds
 * => 5 requests per second to api.manga.com
 * httpUrl = "https://imagecdn.manga.com".toHttpUrlOrNull(), permits = 10, period = 2.minutes
 * => 10 requests per 2 minutes to imagecdn.manga.com
 *
 * @since extension-lib 1.5
 *
 * @param httpUrl {HttpUrl} The url host that this interceptor should handle. Will get url's host by
 * using HttpUrl.host()
 * @param permits {Int}     Number of requests allowed within a period of units.
 * @param period {Duration} The limiting duration. Defaults to 1.seconds.
 */
fun OkHttpClient.Builder.rateLimitHost(
    httpUrl: HttpUrl,
    permits: Int,
    period: Duration = 1.seconds,
) = addInterceptor(
    SpecificHostRateLimitInterceptor(
        httpUrl = httpUrl,
        permits = permits,
        period = period.inWholeMilliseconds,
        unit = TimeUnit.MILLISECONDS,
    ),
)

/**
 * An OkHttp interceptor that handles given url host's rate limiting.
 *
 * Examples:
 *
 * url = "https://api.manga.com", permits = 5, period = 1.seconds
 * => 5 requests per second to api.manga.com
 * url = "https://imagecdn.manga.com", permits = 10, period = 2.minutes
 * => 10 requests per 2 minutes to imagecdn.manga.com
 *
 * @since extension-lib 1.5
 *
 * @param url {String}      The url host that this interceptor should handle. Will get url's host by
 * using HttpUrl.host()
 * @param permits {Int}     Number of requests allowed within a period of units.
 * @param period {Duration} The limiting duration. Defaults to 1.seconds.
 */
fun OkHttpClient.Builder.rateLimitHost(
    url: String,
    permits: Int,
    period: Duration = 1.seconds,
): OkHttpClient.Builder {
    val httpUrl = url.toHttpUrlOrNull() ?: return this

    return addInterceptor(
        SpecificHostRateLimitInterceptor(
            httpUrl = httpUrl,
            permits = permits,
            period = period.inWholeMilliseconds,
            unit = TimeUnit.MILLISECONDS,
        ),
    )
}

class SpecificHostRateLimitInterceptor internal constructor(
    private val host: String,
    private val limiter: RateLimiter,
) : Interceptor {
    constructor(
        httpUrl: HttpUrl,
        permits: Int,
        period: Long,
        unit: TimeUnit,
    ) : this(httpUrl.host, RateLimiter(permits, period, unit))

    override fun intercept(chain: Interceptor.Chain): Response {
        // Ignore canceled calls, otherwise they would jam the queue.
        if (chain.call().isCanceled()) {
            throw IOException("Rate limited call was canceled")
        }

        val request = chain.request()

        if (request.url.host != host) {
            return chain.proceed(request)
        }

        limiter.acquire { chain.call().isCanceled() }

        return chain.proceed(request)
    }
}
