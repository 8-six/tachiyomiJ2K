package eu.kanade.tachiyomi.network.interceptor

import android.os.SystemClock
import java.io.IOException
import java.util.concurrent.TimeUnit

internal class RateLimiter(
    private val permits: Int,
    period: Long,
    unit: TimeUnit,
    private val timeSource: () -> Long = { SystemClock.elapsedRealtime() },
    private val sleeper: (Long) -> Unit = { millis -> Thread.sleep(millis) },
) {
    private val requestQueue = ArrayList<Long>(permits)
    private val rateLimitMillis = unit.toMillis(period)

    init {
        require(permits > 0) { "permits must be > 0, was $permits" }
    }

    fun acquire(isCanceled: () -> Boolean) {
        // A canceled call must not enter the queue, otherwise it holds a permit forever.
        if (isCanceled()) {
            throw IOException("Rate limited call was canceled")
        }

        synchronized(requestQueue) {
            val now = timeSource()
            val waitTime =
                if (requestQueue.size < permits) {
                    0
                } else {
                    val oldestRequest = requestQueue[0]
                    val newestRequest = requestQueue[permits - 1]

                    if (newestRequest - oldestRequest > rateLimitMillis) {
                        0
                    } else {
                        oldestRequest + rateLimitMillis - now
                    }
                }

            if (isCanceled()) {
                throw IOException("Rate limited call was canceled")
            }

            if (requestQueue.size == permits) {
                requestQueue.removeAt(0)
            }

            if (waitTime > 0) {
                requestQueue.add(now + waitTime)
                sleeper(waitTime)
            } else {
                requestQueue.add(now)
            }
        }
    }
}
