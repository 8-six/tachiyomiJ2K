package eu.kanade.tachiyomi.feature.manga.overlays

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.feature.manga.state.CoverCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

// J2K's limit: more than any cover shows.
private const val MAX_SIDE = 2_048
private val JPEG_QUALITIES = listOf(95, 85, 70, 50)

/** A picked picture on its way through the frame. */
@Suppress("InjectDispatcher") // One-off work of the framing dialog, outside the view model.
internal object CoverPicture {
    /**
     * The picture in [source], a file or a cover, turned the way its camera data says, at most [MAX_SIDE] on a side;
     * null when it can't be read.
     */
    suspend fun decode(
        context: Context,
        source: Any,
    ): Bitmap? {
        val request =
            ImageRequest
                .Builder(context)
                .data(source)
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
            encoded(Bitmap.createBitmap(picture, crop.left, crop.top, crop.right - crop.left, crop.bottom - crop.top))
        }

    /** The whole [picture] as a file that can be stored. */
    suspend fun whole(picture: Bitmap): ByteArray = withContext(Dispatchers.Default) { encoded(picture) }

    // Only a very busy picture passes the limit at J2K's quality; it gives up a little of it to fit.
    private fun encoded(picture: Bitmap): ByteArray {
        val files = JPEG_QUALITIES.asSequence().map { quality -> picture.toJpeg(quality) }

        return files.firstOrNull { file -> file.size <= WorkCustomCover.MAX_BYTES } ?: files.last()
    }
}

private fun Bitmap.toJpeg(quality: Int): ByteArray =
    ByteArrayOutputStream()
        .also { output -> compress(Bitmap.CompressFormat.JPEG, quality, output) }
        .toByteArray()
