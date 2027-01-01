package eu.kanade.tachiyomi.data.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult

internal fun decodePageBitmap(bytes: ByteArray): ChapterContentResult<ImageBitmap> {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }

    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = pageSampleSize(width = options.outWidth, height = options.outHeight)

    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

    return if (bitmap == null) failed(ChapterContentFailure.UNREADABLE) else readyPage(bitmap)
}

internal fun isPageImage(bytes: ByteArray): Boolean {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }

    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

    return options.outWidth > 0 && options.outHeight > 0
}

// Android throws while it draws a larger bitmap, which closes the app. Android 16 allows 150 MiB, older ones this.
private const val MAX_DRAWN_BYTES = 100L * 1024 * 1024
private const val BYTES_PER_PIXEL = 4

// How many times smaller, a power of two, a page has to be decoded to be drawn at all.
private fun pageSampleSize(
    width: Int,
    height: Int,
): Int {
    var sample = 1

    while (width.toLong() / sample * (height / sample) * BYTES_PER_PIXEL > MAX_DRAWN_BYTES) sample *= 2

    return sample
}

// A very tall page would take much of the GPU's texture memory before anyone sees it, and may not fit a texture.
private const val MAX_UPLOADED_SIDE = 4096

internal fun isUploadedAhead(
    width: Int,
    height: Int,
): Boolean = width <= MAX_UPLOADED_SIDE && height <= MAX_UPLOADED_SIDE

// Pages are decoded ahead of the turn that shows them, off the main thread; starting the upload to the GPU here too
// keeps that turn's first frame from waiting for it.
private fun readyPage(bitmap: Bitmap): ChapterContentResult<ImageBitmap> {
    if (isUploadedAhead(width = bitmap.width, height = bitmap.height)) bitmap.prepareToDraw()

    return ChapterContentResult.Ready(bitmap.asImageBitmap())
}
