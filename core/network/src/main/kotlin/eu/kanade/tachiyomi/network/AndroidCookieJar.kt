package eu.kanade.tachiyomi.network

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.logging.Level
import java.util.logging.Logger

private const val COOKIE_SESSION_MAX_AGE = -1

private fun Cookie.isAcceptedFrom(url: HttpUrl): Boolean =
    when {
        secure && !url.isHttps -> false
        url.host == domain -> true
        else -> !hostOnly && url.host.endsWith(".$domain")
    }

/** The cookies of the app's WebView. A phone without a WebView has no cookies, and the app must still open there. */
class AndroidCookieJar : CookieJar {
    // Asked for each time: while Android updates the WebView package there is none, and then there is one again.
    // Its absence is only ever a RuntimeException, of a class the SDK hides.
    @Suppress("TooGenericExceptionCaught")
    private val manager: CookieManager?
        get() =
            try {
                CookieManager.getInstance()
            } catch (error: RuntimeException) {
                logger.log(Level.WARNING, "No WebView to keep cookies in: ${error.javaClass.name}")
                null
            }

    override fun saveFromResponse(
        url: HttpUrl,
        cookies: List<Cookie>,
    ) {
        val store = manager ?: return
        val urlString = url.toString()

        for (cookie in cookies) {
            // A cookie saved for another origin must not enter the shared WebView store. The path is not checked:
            // a response may set a cookie for another path of its own host.
            if (cookie.isAcceptedFrom(url)) {
                store.setCookie(urlString, cookie.toString())
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = get(url)

    fun get(url: HttpUrl): List<Cookie> {
        val cookies = manager?.getCookie(url.toString())

        if (cookies.isNullOrEmpty()) {
            return emptyList()
        }

        return cookies
            .split(";")
            .mapNotNull { value ->
                try {
                    Cookie.parse(url, value.trim())
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
    }

    fun remove(
        url: HttpUrl,
        cookieNames: List<String>? = null,
        maxAge: Int = COOKIE_SESSION_MAX_AGE,
    ): Int {
        val urlString = url.toString()
        val store = manager
        val cookies = store?.getCookie(urlString) ?: return 0
        val names = cookies.split(";").map { it.trim().substringBefore("=") }.filter { it.isNotEmpty() }
        val selected = if (cookieNames != null) names.filter { it in cookieNames } else names

        for (name in selected) {
            store.setCookie(urlString, "$name=;Max-Age=$maxAge")
        }

        return selected.size
    }

    // With a callback the WebView wants a thread with a looper, and throws on any other.
    fun removeAll() {
        manager?.removeAllCookies(null)
    }

    private companion object {
        val logger: Logger = Logger.getLogger(AndroidCookieJar::class.java.name)
    }
}
