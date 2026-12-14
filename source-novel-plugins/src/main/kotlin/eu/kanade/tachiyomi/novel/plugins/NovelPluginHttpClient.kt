package eu.kanade.tachiyomi.novel.plugins

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.net.UnknownHostException

internal fun createPluginHttpClient(
    pluginId: String,
    client: OkHttpClient,
    cookieStore: NovelPluginCookies,
    networkPolicy: NovelNetworkPolicy,
): OkHttpClient {
    val builder = client.newBuilder()

    builder.cookieJar(
        object : CookieJar {
            override fun loadForRequest(url: HttpUrl): List<Cookie> = cookieStore.load(pluginId, url)

            override fun saveFromResponse(
                url: HttpUrl,
                cookies: List<Cookie>,
            ) = cookieStore.save(pluginId, url, cookies)
        },
    )
    builder.followRedirects(false)
    builder.followSslRedirects(false)
    builder.dns(
        Dns { hostname ->
            val addresses = client.dns.lookup(hostname)

            if (addresses.isEmpty() || addresses.any { address -> !networkPolicy.allows(address) }) {
                val message = if (addresses.isEmpty()) hostname else "Address not allowed for $hostname"

                throw UnknownHostException(message)
            }

            addresses
        },
    )

    return builder.build()
}
