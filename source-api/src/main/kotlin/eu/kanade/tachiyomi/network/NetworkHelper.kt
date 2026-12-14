package eu.kanade.tachiyomi.network

import android.content.Context
import okhttp3.CookieJar
import okhttp3.OkHttpClient

/**
 * Host-side HTTP services used by extensions. The host provides the concrete implementation
 * through Injekt; this class only defines the ABI that extensions compile against.
 */
open class NetworkHelper(
    context: Context? = null,
) {
    private val storedContext: Context? = context

    open val context: Context
        get() = storedContext ?: error("NetworkHelper was created without a Context")

    open val client: OkHttpClient
        get() = error("NetworkHelper.client is provided by the host")

    @Deprecated("The regular client handles Cloudflare by default")
    open val cloudflareClient: OkHttpClient
        get() = client

    open val defaultUserAgent: String
        get() = DEFAULT_USER_AGENT

    open val cookieJar: CookieJar
        get() = error("NetworkHelper.cookieJar is provided by the host")

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/149.0.0.0 Mobile Safari/537.36"
    }
}
