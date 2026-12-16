package eu.kanade.tachiyomi.core.download

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object CbzArchive {
    private const val ZIP_MAGIC_SIZE = 2
    private const val ZIP_FIRST = 0x50
    private const val ZIP_SECOND = 0x4B
    private const val MIB = 1024L * 1024L
    private const val MAX_ENTRY_BYTES = 64L * MIB
    private const val MAX_TOTAL_BYTES = 256L * MIB
    private const val MAX_ENTRIES = 50_000
    private const val BUFFER_BYTES = 8192
    private const val MAX_OUTPUT_INITIAL_BYTES = 64L * 1024L

    internal data class Limits(
        val maxEntryBytes: Long = MAX_ENTRY_BYTES,
        val maxTotalBytes: Long = MAX_TOTAL_BYTES,
        val maxEntries: Int = MAX_ENTRIES,
    )

    private data class DecodedEntry(
        val name: String,
        val bytes: ByteArray,
    )

    private class DecodeBudget(
        val limits: Limits,
    ) {
        private var totalBytes = 0L
        private var entryBytes = 0L
        private var entryCount = 0

        fun startEntry() {
            entryCount += 1
            entryBytes = 0L

            if (entryCount > limits.maxEntries) {
                throw IOException("CBZ archive has more than ${limits.maxEntries} entries")
            }
        }

        fun addBytes(count: Int) {
            entryBytes += count
            totalBytes += count

            if (entryBytes > limits.maxEntryBytes) {
                throw IOException("CBZ entry is larger than ${limits.maxEntryBytes} bytes")
            }

            if (totalBytes > limits.maxTotalBytes) {
                throw IOException("CBZ archive is larger than ${limits.maxTotalBytes} bytes")
            }
        }
    }

    @Throws(IOException::class)
    fun encode(entries: Map<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()

        ZipOutputStream(output).use { zip ->
            for ((name, bytes) in entries.toSortedMap()) {
                val crc = CRC32().apply { update(bytes) }
                val entry =
                    ZipEntry(name).apply {
                        method = ZipEntry.STORED
                        size = bytes.size.toLong()
                        compressedSize = bytes.size.toLong()
                        this.crc = crc.value
                    }

                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }

        return output.toByteArray()
    }

    @Throws(IOException::class)
    fun decode(archive: ByteArray): Map<String, ByteArray> = decode(archive, Limits())

    @Throws(IOException::class)
    internal fun decode(
        archive: ByteArray,
        limits: Limits,
    ): Map<String, ByteArray> {
        requireZipHeader(archive)

        val entries = sortedMapOf<String, ByteArray>()
        val buffer = ByteArray(BUFFER_BYTES)

        ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
            val budget = DecodeBudget(limits)
            var entry = zip.nextEntry

            while (entry != null) {
                budget.startEntry()

                val decoded = readEntry(zip = zip, entry = entry, budget = budget, buffer = buffer)

                if (decoded != null) {
                    entries[decoded.name] = decoded.bytes
                }

                entry = zip.nextEntry
            }
        }

        return entries
    }

    private fun requireZipHeader(archive: ByteArray) {
        if (archive.size < ZIP_MAGIC_SIZE || archive[0].toInt() != ZIP_FIRST || archive[1].toInt() != ZIP_SECOND) {
            throw IOException("Not a zip archive")
        }
    }

    private fun readEntry(
        zip: ZipInputStream,
        entry: ZipEntry,
        budget: DecodeBudget,
        buffer: ByteArray,
    ): DecodedEntry? {
        val name = entry.name.substringAfterLast('/').substringAfterLast('\\')
        val output =
            if (shouldRetain(entry, name)) {
                val upperBound = minOf(a = budget.limits.maxEntryBytes, b = MAX_OUTPUT_INITIAL_BYTES).coerceAtLeast(0L)
                val initialCapacity = entry.size.coerceIn(minimumValue = 0L, maximumValue = upperBound).toInt()

                ByteArrayOutputStream(initialCapacity)
            } else {
                null
            }

        var read = zip.read(buffer)

        while (read >= 0) {
            if (read > 0) {
                budget.addBytes(read)
                output?.write(buffer, 0, read)
            }

            read = zip.read(buffer)
        }

        return output?.let { stream -> DecodedEntry(name, stream.toByteArray()) }
    }

    private fun shouldRetain(
        entry: ZipEntry,
        name: String,
    ): Boolean = !entry.isDirectory && name.isNotEmpty() && name != "." && name != ".."
}
