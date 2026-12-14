package eu.kanade.tachiyomi.network

import android.content.Context
import java.io.File
import java.util.UUID

class FakeNetworkConfig : NetworkConfig {
    private val cacheDirectoryName = "network_cache_" + UUID.randomUUID()

    override var dohProvider: Int = -1
    override var defaultUserAgent: String = NetworkHelper.DEFAULT_USER_AGENT
    override var isFlareSolverrEnabled: Boolean = false
    override var flareSolverrUrl: String = NetworkConfig.DEFAULT_FLARESOLVERR_URL
    override var flareSolverrTimeoutSeconds: Int = NetworkConfig.DEFAULT_FLARESOLVERR_TIMEOUT_SECONDS
    override var connectTimeoutSeconds: Int = NetworkConfig.DEFAULT_CONNECT_TIMEOUT_SECONDS
    override var readTimeoutSeconds: Int = NetworkConfig.DEFAULT_READ_TIMEOUT_SECONDS
    override var callTimeoutSeconds: Int = NetworkConfig.DEFAULT_CALL_TIMEOUT_SECONDS
    override var cacheSizeBytes: Long = NetworkConfig.DEFAULT_CACHE_SIZE_BYTES

    override fun cacheDirectory(context: Context): File = File(context.cacheDir, cacheDirectoryName)
}
