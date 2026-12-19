package eu.kanade.tachiyomi.data.reader.page

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * J2K's ImageUtil.mergeBitmaps without the hinge gap: two pages side by side on a canvas twice as wide as the wider
 * page, each page centred vertically and pushed toward the spine, over [background] where they leave room. Saved as
 * JPEG at quality 100, as J2K does.
 */
internal object PageJoiner {
    private const val JPEG_QUALITY = 100

    /** The joined JPEG, or null when either page cannot be decoded. */
    fun join(
        first: ByteArray,
        second: ByteArray,
        isFirstOnLeft: Boolean,
        background: Int,
    ): ByteArray? {
        val firstBitmap = decode(first) ?: return null
        val secondBitmap = decode(second)

        return secondBitmap?.let { decoded ->
            join(first = firstBitmap, second = decoded, isFirstOnLeft = isFirstOnLeft, background = background)
        }
    }

    private fun join(
        first: Bitmap,
        second: Bitmap,
        isFirstOnLeft: Boolean,
        background: Int,
    ): ByteArray {
        val maxWidth = max(a = first.width, b = second.width)
        val maxHeight = max(a = first.height, b = second.height)
        val result = createBitmap(width = maxWidth * 2, height = maxHeight)
        val canvas = Canvas(result)

        canvas.drawColor(background)
        canvas.drawPage(page = first.fitted(maxWidth, maxHeight), isOnLeft = isFirstOnLeft, maxWidth = maxWidth)
        canvas.drawPage(page = second.fitted(maxWidth, maxHeight), isOnLeft = !isFirstOnLeft, maxWidth = maxWidth)

        return ByteArrayOutputStream().use { output ->
            result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            output.toByteArray()
        }
    }

    private fun decode(bytes: ByteArray): Bitmap? = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    // As in J2K, a page is scaled only when neither side already matches the larger page.
    private fun Bitmap.fitted(
        maxWidth: Int,
        maxHeight: Int,
    ): Bitmap {
        if (height == maxHeight || width == maxWidth) return this

        val ratio = min(a = maxHeight / height.toFloat(), b = maxWidth / width.toFloat())

        return scale(width = (width * ratio).toInt(), height = (height * ratio).toInt())
    }

    private fun Canvas.drawPage(
        page: Bitmap,
        isOnLeft: Boolean,
        maxWidth: Int,
    ) {
        val left = if (isOnLeft) max(a = maxWidth - page.width, b = 0) else maxWidth
        val top = (height - page.height) / 2

        drawBitmap(
            page,
            Rect(0, 0, page.width, page.height),
            Rect(left, top, left + page.width, top + page.height),
            null,
        )
    }
}
