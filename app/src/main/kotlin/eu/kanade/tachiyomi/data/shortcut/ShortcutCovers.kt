package eu.kanade.tachiyomi.data.shortcut

import android.app.Application
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

/** A work's cover as a launcher icon, as J2K's series shortcuts show it: the cover the user set, else the source's. */
@Inject
class ShortcutCovers(
    private val application: Application,
    private val library: LibraryRepository,
    private val editing: LibraryEditingRepository,
) {
    /** Null when the work has no cover or it does not load, so the shortcut keeps its plain icon. */
    suspend fun icon(
        key: WorkKey,
        maxWidth: Int,
        maxHeight: Int,
    ): Icon? {
        val bitmap = model(key)?.let { model -> load(model = model, width = maxWidth, height = maxHeight) }

        return bitmap?.let { cover ->
            val crop = CoverCrop.square(width = cover.width, height = cover.height)

            Icon.createWithAdaptiveBitmap(Bitmap.createBitmap(cover, crop.x, crop.y, crop.side, crop.side))
        }
    }

    private suspend fun model(key: WorkKey): Any? =
        if (editing.custom.info(key = key, withCover = false)?.hasCover == true) {
            // The memory cache is off for these requests, so no revision is needed to skip a replaced cover.
            CustomCover(key = key, revision = 0L)
        } else {
            val url = library.getWorkMetadata(key)?.thumbnailUrl?.takeIf(String::isNotBlank)

            sourceCover(sourceId = key.sourceId, url = url)
        }

    private suspend fun load(
        model: Any,
        width: Int,
        height: Int,
    ): Bitmap? {
        val request =
            ImageRequest
                .Builder(application)
                .data(model)
                .size(width = width, height = height)
                .scale(Scale.FILL)
                .precision(Precision.EXACT)
                // The launcher keeps its own copy of the icon, so the cache would only hold a second one.
                .memoryCachePolicy(CachePolicy.DISABLED)
                // A hardware bitmap can't be cropped into a new bitmap.
                .allowHardware(false)
                .build()

        val result = application.imageLoader.execute(request) as? SuccessResult

        return result?.run { image.toBitmap() }
    }
}
