package eu.kanade.tachiyomi.data.browse

import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.Uri
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options

private const val SCHEME = "extension-icon"

/** Where Coil finds the icon of an installed extension; the version keeps an update from showing the old one. */
internal fun extensionIconUrl(
    pkgName: String,
    versionCode: Long,
): String = "$SCHEME://$pkgName/$versionCode"

/** Reads the icon from the extension's APK, so it shows with no repository read and no network. */
internal class ExtensionIconFetcher(
    private val pkgName: String,
    private val icon: (pkgName: String) -> Drawable?,
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val drawable = checkNotNull(icon(pkgName)) { "$pkgName is not installed" }

        // Coil keeps only bitmaps in its memory cache.
        return ImageFetchResult(
            image = drawable.toBitmap().asImage(),
            isSampled = false,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val icon: (pkgName: String) -> Drawable?,
    ) : Fetcher.Factory<Uri> {
        override fun create(
            data: Uri,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher? =
            data.authority
                ?.takeIf { data.scheme == SCHEME }
                ?.let { pkgName -> ExtensionIconFetcher(pkgName = pkgName, icon = icon) }
    }
}
