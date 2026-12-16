package eu.kanade.tachiyomi.core.track

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Clients for MockWebServer tests: a short read timeout so timeout tests stay fast. */
object TrackTestClients {
    private const val TIMEOUT_MILLIS = 500L

    fun client(): OkHttpClient =
        OkHttpClient
            .Builder()
            .readTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            .callTimeout(TIMEOUT_MILLIS * 2, TimeUnit.MILLISECONDS)
            .build()
}
