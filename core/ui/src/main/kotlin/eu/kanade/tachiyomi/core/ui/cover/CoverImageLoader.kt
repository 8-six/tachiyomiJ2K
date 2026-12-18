package eu.kanade.tachiyomi.core.ui.cover

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.Call
import okhttp3.OkHttpClient

/**
 * The app's image loader: Coil's defaults plus the custom covers kept in the database. Source covers load
 * through [callFactory], the app's own client, as J2K loads them: its user agent and its Cloudflare cookies,
 * because some covers refuse the user agent Coil's own client sends.
 */
object CoverImageLoader {
    fun create(
        context: PlatformContext,
        customCovers: CustomCoverSource,
        callFactory: () -> Call.Factory = { OkHttpClient() },
    ): ImageLoader {
        val builder = ImageLoader.Builder(context)

        builder.components {
            add(OkHttpNetworkFetcherFactory(callFactory = callFactory))
            add(CustomCoverKeyer())
            add(CustomCoverFetcher.Factory(customCovers))
        }

        return builder.build()
    }
}
