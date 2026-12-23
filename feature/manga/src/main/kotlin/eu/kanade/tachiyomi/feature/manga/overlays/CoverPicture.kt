package eu.kanade.tachiyomi.feature.manga.overlays

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import eu.kanade.tachiyomi.feature.manga.state.CoverCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

// J2K's limit: more than any cover shows.
private const val MAX_SIDE = 2_048
private const val JPEG_QUALITY = 95

/** A picked picture on its way through the frame. */
@Suppress("InjectDispatcher") // One-off work of the framing dialog, outside the view model.
internal object CoverPicture {
    /** The picture turned the way its camera data says, at most [MAX_SIDE] on a side; null when it can't be read. */
    suspend fun decode(
        context: Context,
        bytes: ByteArray,
    ): Bitmap? {
        val request =
            ImageRequest
                .Builder(context)
                .data(bytes)
                .size(MAX_SIDE)
                // A smaller picture keeps its own size instead of growing to the limit.
                .precision(Precision.INEXACT)
                .allowHardware(false)
                .build()

        val result = SingletonImageLoader.get(context).execute(request)

        return (result as? SuccessResult)?.run { image.toBitmap() }
    }

    suspend fun cropped(
        picture: Bitmap,
        crop: CoverCrop,
    ): ByteArray =
        withContext(Dispatchers.Default) {
            val part =
                Bitmap.createBitmap(picture, crop.left, crop.top, crop.right - crop.left, crop.bottom - crop.top)

            ByteArrayOutputStream()
                .also { output -> part.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output) }
                .toByteArray()
        }
}
