package eu.kanade.tachiyomi.data.image.coil

import androidx.core.graphics.drawable.toDrawable
import ca.mpreg.imagedecoder.ImageDecoder
import coil.ImageLoader
import coil.decode.DecodeResult
import coil.decode.Decoder
import coil.decode.ImageDecoderDecoder
import coil.decode.ImageSource
import coil.fetch.SourceResult
import coil.request.Options
import coil.size.Dimension
import eu.kanade.tachiyomi.util.system.ImageUtil
import okio.BufferedSource

/**
 * A [Decoder] that uses built-in [ImageDecoder] to decode images that is not supported by the system.
 */
class TachiyomiImageDecoder(
    private val resources: ImageSource,
    private val options: Options,
) : Decoder {
    override suspend fun decode(): DecodeResult {
        // 8SIX -->
        var sample = 1
        val bitmap =
            resources.source().inputStream().use { stream ->
                ImageDecoder.open(stream).use { decoder ->
                    check(decoder.width > 0 && decoder.height > 0) { "Failed to initialize decoder." }
                    sample = sampleSize(decoder.width, decoder.height)
                    decoder.decodeToBitmap(null, sample)
                }
            }
        // 8SIX <--

        return DecodeResult(
            drawable = bitmap.toDrawable(options.context.resources),
            isSampled = sample > 1,
        )
    }

    // 8SIX -->

    /** The largest power of two that keeps the image at least as big as the requested size. */
    private fun sampleSize(
        width: Int,
        height: Int,
    ): Int {
        val target = options.size
        val targetWidth = (target.width as? Dimension.Pixels)?.px ?: return 1
        val targetHeight = (target.height as? Dimension.Pixels)?.px ?: return 1
        var sample = 1
        while (width / (sample * 2) >= targetWidth && height / (sample * 2) >= targetHeight) sample *= 2
        return sample
    }
    // 8SIX <--

    class Factory : Decoder.Factory {
        override fun create(
            result: SourceResult,
            options: Options,
            imageLoader: ImageLoader,
        ): Decoder? {
            if (!isApplicable(result.source.source())) return null
            return TachiyomiImageDecoder(result.source, options)
        }

        private fun isApplicable(source: BufferedSource): Boolean {
            val type =
                source.peek().inputStream().use {
                    ImageUtil.findImageType(it)
                }
            return when (type) {
                ImageUtil.ImageType.AVIF, ImageUtil.ImageType.JXL, ImageUtil.ImageType.HEIF, ImageUtil.ImageType.JP2 -> true
                else -> false
            }
        }

        override fun equals(other: Any?) = other is ImageDecoderDecoder.Factory

        override fun hashCode() = javaClass.hashCode()
    }
}
