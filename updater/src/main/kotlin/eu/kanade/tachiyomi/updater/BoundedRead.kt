package eu.kanade.tachiyomi.updater

import okio.Buffer
import okio.BufferedSource
import java.io.IOException

/** Reads the whole source as UTF-8, failing when it holds more than [maxBytes]: a broken or hostile server. */
internal fun BufferedSource.readLimited(maxBytes: Long): String =
    Buffer().use { buffer ->
        while (read(buffer, READ_CHUNK) != -1L) {
            if (buffer.size > maxBytes) throw IOException("The response is larger than $maxBytes bytes")
        }

        buffer.readUtf8()
    }

private const val READ_CHUNK = 8_192L
