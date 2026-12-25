package eu.kanade.tachiyomi.feature.webview.state

import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.core.net.toUri
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clears one site from the app-wide WebView store: its cookies (shared with OkHttp through the app cookie jar) and its
 * web storage. Cookie values are never read out; only their names are, to expire them.
 */
@Inject
class AndroidWebSiteData : WebSiteData {
    override suspend fun clear(url: String): Boolean {
        val uri = url.toUri()
        val scheme = uri.scheme?.lowercase()
        val host = uri.host

        val isWeb = scheme == "http" || scheme == "https"

        if (host.isNullOrBlank() || !isWeb) return false

        return withContext(Dispatchers.Main) {
            val manager = cookieManager()

            if (manager != null) {
                for (name in cookieNames(manager.getCookie(url))) {
                    for (variant in expiredCookies(name = name, host = host)) manager.setCookie(url, variant)
                }

                manager.flush()
                WebStorage.getInstance().deleteOrigin(origin(scheme = scheme, host = host, port = uri.port))
            }

            manager != null
        }
    }

    // Null on a phone without a WebView, or while Android updates it: only ever a RuntimeException of a hidden class.
    @Suppress("TooGenericExceptionCaught")
    private fun cookieManager(): CookieManager? =
        try {
            CookieManager.getInstance()
        } catch (error: RuntimeException) {
            Log.w("AndroidWebSiteData", "No WebView data to clear: ${error.javaClass.name}")
            null
        }

    private fun origin(
        scheme: String,
        host: String,
        port: Int,
    ): String = if (port == -1) "$scheme://$host" else "$scheme://$host:$port"

    internal companion object {
        fun cookieNames(header: String?): List<String> =
            header
                .orEmpty()
                .splitToSequence(';')
                .map { pair -> pair.trim().substringBefore('=').trim() }
                .filter { name -> name.isNotEmpty() }
                .distinct()
                .toList()

        // A cookie set for the parent domain only goes with a matching Domain attribute, so both forms are expired.
        fun expiredCookies(
            name: String,
            host: String,
        ): List<String> {
            val parent = host.substringAfter('.', missingDelimiterValue = "").takeIf { it.contains('.') }

            return listOfNotNull(
                "$name=; Max-Age=0",
                "$name=; Max-Age=0; Domain=$host",
                parent?.let { domain -> "$name=; Max-Age=0; Domain=$domain" },
            )
        }
    }
}
