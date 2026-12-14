package eu.kanade.tachiyomi.network

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

private const val COOKIE_SESSION_MAX_AGE = -1

class AndroidCookieJar : CookieJar {
    private val manager = CookieManager.getInstance()

    override fun saveFromResponse(
        url: HttpUrl,
        cookies: List<Cookie>,
    ) {
        val urlString = url.toString()

        for (cookie in cookies) {
            // A cookie saved for another origin must not enter the shared WebView store.
            if (cookie.matches(url)) {
                manager.setCookie(urlString, cookie.toString())
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = get(url)

    fun get(url: HttpUrl): List<Cookie> {
        val cookies = manager.getCookie(url.toString())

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
        val cookies = manager.getCookie(urlString) ?: return 0
        val names = cookies.split(";").map { it.trim().substringBefore("=") }.filter { it.isNotEmpty() }
        val selected = if (cookieNames != null) names.filter { it in cookieNames } else names

        for (name in selected) {
            manager.setCookie(urlString, "$name=;Max-Age=$maxAge")
        }

        return selected.size
    }

    fun removeAll() {
        manager.removeAllCookies {}
    }
}
