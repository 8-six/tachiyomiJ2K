package eu.kanade.tachiyomi.core.ui.cover

import coil3.ImageLoader
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.Options
import coil3.toUri
import okhttp3.Call

/** Coil's network fetcher, run with the client and headers of the cover's source. The disk cache key is the URL. */
internal class SourceCoverFetcher(
    private val data: SourceCover,
    private val options: Options,
    private val imageLoader: ImageLoader,
    private val requests: SourceCoverRequests,
    private val plainCalls: () -> Call.Factory,
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val calls = requests.requestFor(data.sourceId)?.asCallFactory() ?: plainCalls()
        val network = OkHttpNetworkFetcherFactory(callFactory = { calls })

        return network.create(data.url.toUri(), options, imageLoader)?.fetch()
    }

    // What the request already carries, such as its cache headers, wins over the source's.
    private fun SourceCoverRequest.asCallFactory(): Call.Factory =
        Call.Factory { request ->
            val builder = request.newBuilder()
            val missing = headers.names().filter { name -> request.header(name) == null }

            missing.forEach { name -> headers.values(name).forEach { value -> builder.addHeader(name, value) } }

            callFactory.newCall(builder.build())
        }

    class Factory(
        private val requests: SourceCoverRequests,
        private val plainCalls: () -> Call.Factory,
    ) : Fetcher.Factory<SourceCover> {
        override fun create(
            data: SourceCover,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher =
            SourceCoverFetcher(
                data = data,
                options = options,
                imageLoader = imageLoader,
                requests = requests,
                plainCalls = plainCalls,
            )
    }
}
