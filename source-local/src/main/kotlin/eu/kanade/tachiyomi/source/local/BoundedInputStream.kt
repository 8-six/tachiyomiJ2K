package eu.kanade.tachiyomi.source.local

import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/** Stops a decompression bomb: an entry can declare a small size and still inflate without bound. */
internal class BoundedInputStream(
    input: InputStream,
    private val limit: Long,
) : FilterInputStream(input) {
    private var count = 0L

    override fun read(): Int {
        val value = super.read()

        if (value != -1) {
            advance(1)
        }

        return value
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        val read = super.read(buffer, offset, length)

        if (read > 0) {
            advance(read.toLong())
        }

        return read
    }

    override fun skip(n: Long): Long = super.skip(n).also(::advance)

    override fun markSupported(): Boolean = false

    private fun advance(bytes: Long) {
        count += bytes

        if (count > limit) {
            throw IOException("Entry is larger than $limit bytes")
        }
    }
}

private const val BUFFER_BYTES = 8192

/** Null when the stream holds more than [limit] bytes. */
internal fun InputStream.readAtMost(limit: Int): ByteArray? {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(BUFFER_BYTES)
    var read = read(buffer)

    while (read >= 0 && bytes.size() <= limit) {
        bytes.write(buffer, 0, read)
        read = read(buffer)
    }

    return bytes.toByteArray().takeIf { it.size <= limit }
}

/** The first [size] bytes, or fewer when the stream ends sooner. */
internal fun InputStream.readPrefix(size: Int): ByteArray {
    val buffer = ByteArray(size)
    var filled = 0
    var read = 0

    while (filled < size && read >= 0) {
        read = read(buffer, filled, size - filled)

        if (read > 0) {
            filled += read
        }
    }

    return buffer.copyOf(filled)
}
