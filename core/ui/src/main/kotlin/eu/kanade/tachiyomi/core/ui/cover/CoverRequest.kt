package eu.kanade.tachiyomi.core.ui.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest

/**
 * The request for a cover drawn without [CoverImage]'s placeholders, under the same memory cache key, so every page
 * that shows this cover starts from the picture already there.
 */
@Composable
fun rememberCoverRequest(model: Any): ImageRequest {
    val context = LocalPlatformContext.current

    return remember(key1 = context, key2 = model) {
        ImageRequest
            .Builder(context)
            .data(model)
            .memoryCacheKey(coverCacheKey(model))
            // Drawn in the first frame: a cover that flies back is its tile's, and must not be blank on the way.
            .placeholderMemoryCacheKey(coverCacheKey(model))
            .build()
    }
}
