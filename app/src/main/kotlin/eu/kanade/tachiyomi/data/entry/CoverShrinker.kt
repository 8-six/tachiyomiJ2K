package eu.kanade.tachiyomi.data.entry

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/** Makes a picture too large to keep as a custom cover small enough: no wider than a phone shows, as JPEG. */
internal object CoverShrinker {
    // Twice the width from which a cover is sharp on the work's page.
    private const val MIN_WIDTH = 1200
    private const val QUALITY = 90

    /** Null when [bytes] aren't a picture. */
    fun shrink(bytes: ByteArray): ByteArray? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }

        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

        options.inJustDecodeBounds = false
        options.inSampleSize = 1

        while (options.outWidth / (options.inSampleSize * 2) >= MIN_WIDTH) options.inSampleSize *= 2

        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null

        return ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)
            bitmap.recycle()
            output.toByteArray()
        }
    }
}
