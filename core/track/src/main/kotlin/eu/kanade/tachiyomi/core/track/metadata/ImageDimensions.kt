package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.awaitSuccess
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

// The size is near the start of every supported format; JPEG metadata before its frame header needs the most room.
private const val MEASURE_BYTES = 64 * 1024

private const val PNG_SIGNATURE = 0x89
private const val PNG_MIN_SIZE = 24
private const val PNG_WIDTH = 16
private const val PNG_HEIGHT = 20

private const val JPEG_MARKER = 0xFF
private const val JPEG_START_OF_IMAGE = 0xD8
private const val JPEG_MIN_SIZE = 4
private const val JPEG_FIRST_SEGMENT = 2
private const val JPEG_MARKER_LENGTH = 2
private const val JPEG_TEMPORARY = 0x01
private const val JPEG_FIRST_RESTART = 0xD0

// Start of frame markers, apart from the ones in that range that aren't frames: DHT, JPG and DAC.
private val jpegStartOfFrame = (0xC0..0xCF).toSet() - setOf(0xC4, 0xC8, 0xCC)

// From a start of frame marker: its length, the precision, then height and width.
private const val JPEG_SOF_HEIGHT = 5
private const val JPEG_SOF_WIDTH = 7
private const val JPEG_SOF_END = 9

private const val GIF_MIN_SIZE = 10
private const val GIF_WIDTH = 6
private const val GIF_HEIGHT = 8

private const val WEBP_MIN_SIZE = 30
private const val WEBP_FORMAT = 8
private const val WEBP_CHUNK = 12
private const val WEBP_SIZE_MASK = 0x3FFF
private const val WEBP_LOSSY_START_CODE = 23
private val webpLossyStartCode = listOf(0x9D, 0x01, 0x2A)
private const val WEBP_LOSSY_WIDTH = 26
private const val WEBP_LOSSY_HEIGHT = 28
private const val WEBP_LOSSLESS_SIGNATURE_OFFSET = 20
private const val WEBP_LOSSLESS_SIGNATURE = 0x2F
private const val WEBP_LOSSLESS_BITS = 21
private const val WEBP_LOSSLESS_HEIGHT_SHIFT = 14
private const val WEBP_EXTENDED_WIDTH = 24
private const val WEBP_EXTENDED_HEIGHT = 27

/**
 * Reads the size of an image from the start of its file, so covers can be compared without downloading them: the
 * first few kilobytes are enough for PNG, GIF, WebP and JPEG.
 */
object ImageDimensions {
    /** Width and height in pixels, or null if the bytes aren't (the start of) a known image. */
    fun parse(bytes: ByteArray): Pair<Int, Int>? =
        when {
            bytes.isPng() -> png(bytes)
            bytes.isJpeg() -> jpeg(bytes)
            bytes.isWebp() -> webp(bytes)
            bytes.isGif() -> gif(bytes)
            else -> null
        }?.takeIf { (width, height) -> width > 0 && height > 0 }

    /**
     * The size of the image at [url], read from at most its first 64 KiB, or null if it can't be loaded or told.
     * Cancellable while it waits for the server; [syncId] is the tracker the cover came from, for the errors.
     */
    suspend fun measure(
        client: OkHttpClient,
        url: String,
        syncId: Int,
    ): Pair<Int, Int>? {
        val httpUrl = url.toHttpUrlOrNull() ?: return null
        val request =
            Request
                .Builder()
                .url(httpUrl)
                .header(name = "Range", value = "bytes=0-${MEASURE_BYTES - 1}")
                .build()

        return try {
            client.awaitSuccess(syncId = syncId, request = request).use { response ->
                parse(response.headBytes())
            }
        } catch (_: IOException) {
            null
        }
    }

    // The server may ignore the range and send everything, so only this much is taken.
    @Suppress("MissingUseCall") // The source belongs to the response, which the caller's `use` closes.
    private fun Response.headBytes(): ByteArray {
        val source = body.source()

        source.request(MEASURE_BYTES.toLong())

        return source.buffer.readByteArray(byteCount = minOf(a = source.buffer.size, b = MEASURE_BYTES.toLong()))
    }

    private fun ByteArray.isPng(): Boolean =
        size >= PNG_MIN_SIZE && uByteAt(0) == PNG_SIGNATURE && fourCc(offset = 0).endsWith("PNG")

    private fun ByteArray.isJpeg(): Boolean =
        size >= JPEG_MIN_SIZE && uByteAt(0) == JPEG_MARKER && uByteAt(1) == JPEG_START_OF_IMAGE

    private fun ByteArray.isGif(): Boolean = size >= GIF_MIN_SIZE && fourCc(offset = 0).startsWith("GIF")

    private fun ByteArray.isWebp(): Boolean =
        size >= WEBP_MIN_SIZE && fourCc(offset = 0) == "RIFF" && fourCc(offset = WEBP_FORMAT) == "WEBP"

    private fun png(bytes: ByteArray): Pair<Int, Int> = bytes.beU32(PNG_WIDTH) to bytes.beU32(PNG_HEIGHT)

    private fun gif(bytes: ByteArray): Pair<Int, Int> = bytes.leU16(GIF_WIDTH) to bytes.leU16(GIF_HEIGHT)

    private fun webp(bytes: ByteArray): Pair<Int, Int>? =
        when (bytes.fourCc(offset = WEBP_CHUNK)) {
            // Lossy: after the frame tag comes a start code and then two 14 bit sizes.
            "VP8 " -> {
                val hasStartCode =
                    webpLossyStartCode.withIndex().all { (index, value) ->
                        bytes.uByteAt(WEBP_LOSSY_START_CODE + index) == value
                    }

                val width = bytes.leU16(WEBP_LOSSY_WIDTH) and WEBP_SIZE_MASK
                val height = bytes.leU16(WEBP_LOSSY_HEIGHT) and WEBP_SIZE_MASK

                if (hasStartCode) width to height else null
            }

            // Lossless: a signature byte and then two 14 bit sizes, each one less than the real one.
            "VP8L" -> {
                if (bytes.uByteAt(WEBP_LOSSLESS_SIGNATURE_OFFSET) == WEBP_LOSSLESS_SIGNATURE) {
                    val bits = bytes.leU32(WEBP_LOSSLESS_BITS)
                    val width = (bits and WEBP_SIZE_MASK) + 1
                    val height = (bits shr WEBP_LOSSLESS_HEIGHT_SHIFT and WEBP_SIZE_MASK) + 1

                    width to height
                } else {
                    null
                }
            }

            // Extended: the canvas, each size one less than the real one.
            "VP8X" -> {
                bytes.leU24(WEBP_EXTENDED_WIDTH) + 1 to bytes.leU24(WEBP_EXTENDED_HEIGHT) + 1
            }

            else -> {
                null
            }
        }

    private fun jpeg(bytes: ByteArray): Pair<Int, Int>? {
        var i = JPEG_FIRST_SEGMENT

        while (i + JPEG_SOF_END < bytes.size) {
            val marker = bytes.uByteAt(i + 1)

            when {
                // Not a marker, or padding before one.
                bytes.uByteAt(i) != JPEG_MARKER || marker == JPEG_MARKER -> {
                    i++
                }

                // Standalone markers have no length.
                marker == JPEG_TEMPORARY || marker in JPEG_FIRST_RESTART..JPEG_START_OF_IMAGE -> {
                    i += JPEG_MARKER_LENGTH
                }

                marker in jpegStartOfFrame -> {
                    return bytes.beU16(i + JPEG_SOF_WIDTH) to bytes.beU16(i + JPEG_SOF_HEIGHT)
                }

                else -> {
                    i += JPEG_MARKER_LENGTH + bytes.beU16(i + JPEG_MARKER_LENGTH)
                }
            }
        }

        return null
    }
}
