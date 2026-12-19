package eu.kanade.tachiyomi.core.ui.cover

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.Buffer

/** Loads a [CustomCover] from the database; the bytes never touch the disk cache. */
internal class CustomCoverFetcher(
    private val cover: CustomCover,
    private val options: Options,
    private val source: CustomCoverSource,
) : Fetcher {
    // Coil owns and closes the buffered source once it has decoded it.
    @Suppress("MissingUseCall")
    override suspend fun fetch(): FetchResult {
        val bytes = checkNotNull(source.cover(cover.key)) { "custom cover is gone" }

        return SourceFetchResult(
            source = ImageSource(source = Buffer().write(bytes), fileSystem = options.fileSystem),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val source: CustomCoverSource,
    ) : Fetcher.Factory<CustomCover> {
        override fun create(
            data: CustomCover,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = CustomCoverFetcher(cover = data, options = options, source = source)
    }
}
