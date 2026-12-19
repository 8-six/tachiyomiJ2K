package eu.kanade.tachiyomi.core.track.anilist

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * At most [permits] requests in any [periodMillis], as J2K's `rateLimit(permits = 85, period = 1.minutes)`
 * for AniList. Waits on the OkHttp thread and gives up when the call is cancelled meanwhile.
 */
internal class AnilistRateLimit(
    private val permits: Int,
    private val periodMillis: Long,
) : Interceptor {
    private val sent = ArrayDeque<Long>()

    @Suppress("MissingUseCall") // An interceptor hands the response on; its caller closes it.
    override fun intercept(chain: Interceptor.Chain): Response {
        var waitMillis = reserve()

        while (waitMillis > 0) {
            if (chain.call().isCanceled()) {
                throw IOException("Canceled")
            }

            Thread.sleep(waitMillis.coerceAtMost(maximumValue = POLL_MILLIS))
            waitMillis = reserve()
        }

        return chain.proceed(chain.request())
    }

    // Takes a permit and returns 0, or returns how long to wait for the next one.
    private fun reserve(): Long =
        synchronized(sent) {
            val now = System.nanoTime()
            val period = TimeUnit.MILLISECONDS.toNanos(periodMillis)

            while (sent.isNotEmpty() && now - sent.first() >= period) {
                sent.removeFirst()
            }

            if (sent.size < permits) {
                sent.addLast(now)
                0L
            } else {
                TimeUnit.NANOSECONDS.toMillis(sent.first() + period - now) + 1
            }
        }

    private companion object {
        const val POLL_MILLIS = 100L
    }
}
