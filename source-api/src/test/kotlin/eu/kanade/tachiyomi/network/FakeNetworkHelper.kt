package eu.kanade.tachiyomi.network

import okhttp3.CookieJar
import okhttp3.OkHttpClient

class FakeNetworkHelper : NetworkHelper() {
    override val client: OkHttpClient = OkHttpClient.Builder().build()

    override val defaultUserAgent: String = "TestUserAgent/1.0"

    override val cookieJar: CookieJar = CookieJar.NO_COOKIES
}
