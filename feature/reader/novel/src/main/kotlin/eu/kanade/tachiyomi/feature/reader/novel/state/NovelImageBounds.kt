@file:Suppress("MagicNumber") // Byte offsets and bit fields of the image formats' headers.

package eu.kanade.tachiyomi.feature.reader.novel.state

import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Reads the pixel size of a PNG, GIF, JPEG or WebP file from its header, without decoding it, so a chapter can keep
 * room for an illustration of the right shape before it loads. Reads at most [MAX_HEADER_BYTES].
 */
object NovelImageBounds {
    private const val MAX_HEADER_BYTES = 512 * 1024
    private const val BYTE_MASK = 0xFF
    private const val SHORT_MASK = 0xFFFF
    private const val BITS_14 = 0x3FFF
    private const val BITS_24 = 0xFFFFFF
    private const val PNG_SIGNATURE = 0x89504E47.toInt()
    private const val GIF_SIGNATURE = 0x47494638
    private const val RIFF_SIGNATURE = 0x52494646
    private const val WEBP_SIGNATURE = 0x57454250
    private const val VP8 = 0x56503820
    private const val VP8L = 0x5650384C
    private const val VP8X = 0x56503858
    private const val JPEG_START = 0xFFD8
    private const val MARKER = 0xFF
    private const val START_OF_SCAN = 0xDA
    private val JPEG_FRAMES = (0xC0..0xCF) - setOf(0xC4, 0xC8, 0xCC)
    private val STANDALONE_MARKERS = (0xD0..0xD9) + 0x01

    /** The size of the image file at [path], or null when it is missing, unreadable or of another format. */
    @Suppress("SwallowedException") // A file that cannot be read keeps the default shape; the image may still load.
    fun read(path: String): NovelImageSize? =
        try {
            File(path).inputStream().buffered().use { stream -> read(stream) }
        } catch (error: IOException) {
            null
        }

    /** The size in the header [stream] starts with, or null. Leaves the stream partly read. */
    @Suppress("SwallowedException") // A header cut short is not an image whose size can be known.
    fun read(stream: InputStream): NovelImageSize? =
        try {
            // Closing the bounded wrapper leaves [stream] open: it belongs to the caller.
            DataInputStream(BoundedStream(stream)).use { input ->
                val first = input.readInt()

                when {
                    first == PNG_SIGNATURE -> png(input)
                    first == GIF_SIGNATURE -> gif(input)
                    first == RIFF_SIGNATURE -> webp(input)
                    first ushr Short.SIZE_BITS == JPEG_START -> jpeg(input, first and SHORT_MASK)
                    else -> null
                }?.takeIf { size -> size.width > 0 && size.height > 0 }
            }
        } catch (error: EOFException) {
            null
        }

    private fun png(input: DataInputStream): NovelImageSize {
        // Signature end (4), IHDR length (4) and type (4), then width and height.
        input.skipFully(12)

        return NovelImageSize(width = input.readInt(), height = input.readInt())
    }

    private fun gif(input: DataInputStream): NovelImageSize {
        input.skipFully(2)

        return NovelImageSize(width = input.readLittleShort(), height = input.readLittleShort())
    }

    private fun webp(input: DataInputStream): NovelImageSize? {
        input.skipFully(4)

        if (input.readInt() != WEBP_SIGNATURE) return null

        return when (input.readInt()) {
            VP8 -> {
                // Chunk size (4), frame tag (3) and start code (3), then 14-bit width and height.
                input.skipFully(10)
                NovelImageSize(
                    width = input.readLittleShort() and BITS_14,
                    height = input.readLittleShort() and BITS_14,
                )
            }

            VP8L -> {
                input.skipFully(5)
                val bits = input.readLittleInt()

                NovelImageSize(width = (bits and BITS_14) + 1, height = (bits ushr 14 and BITS_14) + 1)
            }

            VP8X -> {
                input.skipFully(8)
                NovelImageSize(width = input.readLittle24() + 1, height = input.readLittle24() + 1)
            }

            else -> {
                null
            }
        }
    }

    // Walks the segments to the first frame header; the stream already read the start marker and the next marker.
    private fun jpeg(
        input: DataInputStream,
        firstMarker: Int,
    ): NovelImageSize? {
        var marker = firstMarker and BYTE_MASK
        var size: NovelImageSize? = null

        while (size == null && marker != START_OF_SCAN) {
            when {
                marker in JPEG_FRAMES -> {
                    input.skipFully(3)
                    val height = input.readUnsignedShort()

                    size = NovelImageSize(width = input.readUnsignedShort(), height = height)
                }

                marker !in STANDALONE_MARKERS -> {
                    input.skipFully(input.readUnsignedShort() - 2)
                }
            }

            if (size == null) marker = nextMarker(input)
        }

        return size
    }

    private fun nextMarker(input: DataInputStream): Int {
        var byte = input.readUnsignedByte()

        while (byte != MARKER) byte = input.readUnsignedByte()
        while (byte == MARKER) byte = input.readUnsignedByte()

        return byte
    }

    private fun DataInputStream.skipFully(count: Int) {
        var left = count

        while (left > 0) {
            val skipped = skipBytes(left)

            if (skipped <= 0) {
                readUnsignedByte()
                left--
            } else {
                left -= skipped
            }
        }
    }

    private fun DataInputStream.readLittleShort(): Int = readUnsignedByte() or (readUnsignedByte() shl Byte.SIZE_BITS)

    private fun DataInputStream.readLittle24(): Int =
        readLittleShort() or (readUnsignedByte() shl Short.SIZE_BITS) and BITS_24

    private fun DataInputStream.readLittleInt(): Int = readLittleShort() or (readLittleShort() shl Short.SIZE_BITS)

    // Ends the read after the header budget, so a JPEG with huge or endless segments cannot keep the loader busy.
    private class BoundedStream(
        private val stream: InputStream,
    ) : InputStream() {
        private var left = MAX_HEADER_BYTES

        override fun read(): Int {
            if (left <= 0) return -1
            left--

            return stream.read()
        }
    }
}
