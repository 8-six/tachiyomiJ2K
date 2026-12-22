package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.novel.runtime.webOrigin
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

internal object NovelImageRequests {
    fun sameOriginHeaders(
        base: String?,
        target: HttpUrl,
        headers: Headers,
    ): Headers = if (base?.toHttpUrlOrNull()?.webOrigin() == target.webOrigin()) headers else Headers.Builder().build()

    val client by lazy {
        Injekt
            .get<NetworkHelper>()
            .client
            .newBuilder()
            .followSslRedirects(false)
            .addNetworkInterceptor { chain ->
                val initial = chain.call().request()
                val request = chain.request()
                if (initial.url.webOrigin() == request.url.webOrigin()) return@addNetworkInterceptor chain.proceed(request)
                val redirected = request.newBuilder()
                initial.headers.names().forEach { name ->
                    if (!name.equals("User-Agent", ignoreCase = true)) redirected.removeHeader(name)
                }
                chain.proceed(redirected.build())
            }.build()
    }
}
