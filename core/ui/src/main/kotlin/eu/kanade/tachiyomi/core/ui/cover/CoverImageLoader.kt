package eu.kanade.tachiyomi.core.ui.cover

import coil3.ImageLoader
import coil3.PlatformContext

/** The app's image loader: Coil's defaults plus the custom covers kept in the database. */
object CoverImageLoader {
    fun create(
        context: PlatformContext,
        customCovers: CustomCoverSource,
    ): ImageLoader {
        val builder = ImageLoader.Builder(context)

        builder.components {
            add(CustomCoverKeyer())
            add(CustomCoverFetcher.Factory(customCovers))
        }

        return builder.build()
    }
}
