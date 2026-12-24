package eu.kanade.tachiyomi.core.ui.cover

import coil3.ComponentRegistry
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.Call
import okhttp3.OkHttpClient

/**
 * The app's image loader: Coil's defaults plus the custom covers kept in the database. Source covers load
 * through [callFactory], the app's own client, as J2K loads them: its user agent and its Cloudflare cookies,
 * because some covers refuse the user agent Coil's own client sends. [components] adds what only the app can load.
 */
object CoverImageLoader {
    // J2K's share of the app's memory for decoded pictures; Coil's own is half of it.
    private const val MEMORY_CACHE_SHARE = 0.4

    fun create(
        context: PlatformContext,
        customCovers: CustomCoverSource,
        sourceCovers: SourceCoverRequests = SourceCoverRequests { null },
        callFactory: () -> Call.Factory = { OkHttpClient() },
        components: ComponentRegistry.Builder.() -> Unit = {},
    ): ImageLoader {
        val builder = ImageLoader.Builder(context)

        // Covers already decoded come back at once when the library scrolls or regroups.
        builder.memoryCache { MemoryCache.Builder().maxSizePercent(context, MEMORY_CACHE_SHARE).build() }
        builder.components {
            add(OkHttpNetworkFetcherFactory(callFactory = callFactory))
            add(CustomCoverKeyer())
            add(CustomCoverFetcher.Factory(customCovers))
            add(SourceCoverKeyer())
            add(SourceCoverFetcher.Factory(sourceCovers, callFactory))
            components()
        }

        return builder.build()
    }
}
