package eu.kanade.tachiyomi.data.entry

import android.app.Application
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.ui.cover.SourceCover
import eu.kanade.tachiyomi.core.ui.cover.coverCacheKey
import eu.kanade.tachiyomi.feature.manga.state.EntryCover
import eu.kanade.tachiyomi.feature.manga.state.EntryPictures

/** Loads a cover past Coil's caches and writes it over what they held, so every page draws the new one at once. */
@Inject
@ContributesBinding(AppScope::class)
class CoilEntryPictures(
    private val application: Application,
) : EntryPictures {
    override suspend fun reload(cover: EntryCover): Boolean {
        val model = cover.sourceModel as? SourceCover ?: return false
        val request =
            ImageRequest
                .Builder(application)
                .data(model)
                .memoryCacheKey(coverCacheKey(model))
                .memoryCachePolicy(CachePolicy.WRITE_ONLY)
                .diskCachePolicy(CachePolicy.WRITE_ONLY)
                .build()

        return SingletonImageLoader.get(application).execute(request) is SuccessResult
    }
}
