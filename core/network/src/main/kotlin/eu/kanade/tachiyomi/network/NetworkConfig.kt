package eu.kanade.tachiyomi.network

import android.content.Context
import java.io.File

interface NetworkConfig {
    val dohProvider: Int
        get() = NO_DOH_PROVIDER

    val defaultUserAgent: String
        get() = NetworkHelper.DEFAULT_USER_AGENT

    val isFlareSolverrEnabled: Boolean
        get() = false

    val flareSolverrUrl: String
        get() = DEFAULT_FLARESOLVERR_URL

    val flareSolverrTimeoutSeconds: Int
        get() = DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS

    val connectTimeoutSeconds: Int
        get() = DEFAULT_CONNECT_TIMEOUT_SECONDS

    val readTimeoutSeconds: Int
        get() = DEFAULT_READ_TIMEOUT_SECONDS

    val callTimeoutSeconds: Int
        get() = DEFAULT_CALL_TIMEOUT_SECONDS

    val cacheSizeBytes: Long
        get() = DEFAULT_CACHE_SIZE_BYTES

    fun cacheDirectory(context: Context): File = File(context.cacheDir, DEFAULT_CACHE_DIRECTORY)

    companion object {
        const val DEFAULT_FLARESOLVERR_URL = "http://localhost:8191"
        const val DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS = 60
        const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 30
        const val DEFAULT_READ_TIMEOUT_SECONDS = 30
        const val DEFAULT_CALL_TIMEOUT_SECONDS = 120
        const val DEFAULT_CACHE_DIRECTORY = "network_cache"
        const val DEFAULT_CACHE_SIZE_BYTES = 5L * 1024 * 1024
    }
}

private const val NO_DOH_PROVIDER = -1
