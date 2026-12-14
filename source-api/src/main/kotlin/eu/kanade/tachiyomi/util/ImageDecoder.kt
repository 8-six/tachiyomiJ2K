package eu.kanade.tachiyomi.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.IOException
import java.io.InputStream

/**
 * Decodes an image with the host's decoder. Extensions call this for formats the platform cannot
 * always decode (AVIF, JPEG XL, HEIF); the host can install its own decoder with [configure].
 */
object ImageDecoder {
    @Volatile
    private var decoder: (InputStream) -> Bitmap? = { stream -> BitmapFactory.decodeStream(stream) }

    fun configure(decoder: (InputStream) -> Bitmap?) {
        this.decoder = decoder
    }

    /**
     * Reads [stream] to the end; the caller keeps ownership of the stream and closes it.
     * @throws IOException when the image cannot be decoded.
     */
    fun decode(stream: InputStream): Bitmap {
        val decoded = decoder(stream) ?: throw IOException("Image could not be decoded")

        if (decoded.config == Bitmap.Config.ARGB_8888) {
            return decoded
        }

        val converted = decoded.copy(Bitmap.Config.ARGB_8888, false)

        decoded.recycle()

        return converted ?: throw IOException("Image could not be converted to ARGB_8888")
    }
}
