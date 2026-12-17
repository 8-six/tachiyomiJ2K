package eu.kanade.tachiyomi.feature.manga.state

import android.graphics.BitmapFactory
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** A picture the user picked as a work's cover, read no further than the 4 MiB limit. */
sealed interface CoverFile {
    // A data class would compare the array by reference, and copying up to 4 MiB to compare it buys nothing.
    @Suppress("UseDataClass")
    class Read(
        val bytes: ByteArray,
    ) : CoverFile

    data object TooLarge : CoverFile

    data object Unreadable : CoverFile

    companion object {
        private const val CHUNK_BYTES = 64 * 1024

        /** Stops one byte past the limit, so a huge file never fills the memory. */
        fun from(stream: InputStream): CoverFile {
            val output = ByteArrayOutputStream()
            val chunk = ByteArray(CHUNK_BYTES)
            var count = stream.read(chunk)

            while (count >= 0 && output.size() <= WorkCustomCover.MAX_BYTES) {
                output.write(chunk, 0, count)
                count = stream.read(chunk)
            }

            val bytes = output.toByteArray()

            return when {
                bytes.size > WorkCustomCover.MAX_BYTES -> TooLarge
                isImage(bytes) -> Read(bytes)
                else -> Unreadable
            }
        }

        private fun isImage(bytes: ByteArray): Boolean {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }

            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

            return options.outWidth > 0 && options.outHeight > 0
        }
    }
}
