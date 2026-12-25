package eu.kanade.tachiyomi.core.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import coil3.size.Size
import coil3.transform.Transformation

// A soft shadow round an icon is not part of it.
private const val SEEN_ALPHA = 48

/**
 * Cuts the clear margin an extension's icon comes with, each one its own, so all of them fill their box. The cut is a
 * square, which keeps a wide or tall icon whole.
 */
internal object TrimmedIcon : Transformation() {
    override val cacheKey: String = "trimmed_icon"

    override suspend fun transform(
        input: Bitmap,
        size: Size,
    ): Bitmap {
        val seen = input.seenSquare()

        return if (seen == null || seen.width() >= maxOf(a = input.width, b = input.height)) input else input.cut(seen)
    }
}

private fun Bitmap.seenSquare(): Rect? {
    val pixels = IntArray(width * height)

    getPixels(pixels, 0, width, 0, 0, width, height)

    val seen = pixels.indices.filter { index -> Color.alpha(pixels[index]) > SEEN_ALPHA }

    if (seen.isEmpty()) return null

    val left = seen.minOf { index -> index % width }
    val right = seen.maxOf { index -> index % width }
    val top = seen.first() / width
    val bottom = seen.last() / width
    val side = maxOf(a = right - left, b = bottom - top) + 1

    val x = (left + right + 1 - side) / 2
    val y = (top + bottom + 1 - side) / 2

    return Rect(x, y, x + side, y + side)
}

private fun Bitmap.cut(square: Rect): Bitmap {
    val cut = createBitmap(width = square.width(), height = square.height())

    Canvas(cut).drawBitmap(this, -square.left.toFloat(), -square.top.toFloat(), null)

    return cut
}
