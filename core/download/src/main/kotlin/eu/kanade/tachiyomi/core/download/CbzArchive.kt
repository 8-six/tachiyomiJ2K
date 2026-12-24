package eu.kanade.tachiyomi.core.download

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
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

    /** The file names of an archive, sorted, and the bytes of those that were asked for. */
    internal data class Contents(
        val names: List<String>,
        val entries: Map<String, ByteArray>,
    )

    private data class DecodedEntry(
        val name: String,
        val bytes: ByteArray?,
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

        fun addBytes(
            count: Int,
            isCounted: Boolean,
        ) {
            entryBytes += count

            // A page that is only passed over takes no memory, so a long chapter opens a page at a time.
            if (isCounted) totalBytes += count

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

        write(output = output, names = entries.keys, read = entries::getValue)

        return output.toByteArray()
    }

    /** Writes the archive entry by entry: only one of the files that [read] gives is in memory at a time. */
    @Throws(IOException::class)
    internal fun write(
        output: OutputStream,
        names: Collection<String>,
        read: (String) -> ByteArray,
    ) {
        ZipOutputStream(output).use { zip ->
            for (name in names.sorted()) {
                val bytes = read(name)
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
    }

    @Throws(IOException::class)
    fun decode(archive: ByteArray): Map<String, ByteArray> = decode(archive, Limits())

    @Throws(IOException::class)
    internal fun decode(
        archive: ByteArray,
        limits: Limits,
    ): Map<String, ByteArray> = read(input = archive.inputStream(), limits = limits) { true }.entries

    /** Goes through the archive once, keeping in memory only the files that [isKept] picks. */
    @Throws(IOException::class)
    internal fun read(
        input: InputStream,
        limits: Limits = Limits(),
        isKept: (String) -> Boolean,
    ): Contents = input.buffered().use { source -> readEntries(source = source, limits = limits, isKept = isKept) }

    private fun readEntries(
        source: BufferedInputStream,
        limits: Limits,
        isKept: (String) -> Boolean,
    ): Contents {
        requireZipHeader(source)

        val names = sortedSetOf<String>()
        val entries = sortedMapOf<String, ByteArray>()
        val buffer = ByteArray(BUFFER_BYTES)

        // Names marked as UTF-8 are read as such; this one takes any other byte, where UTF-8 would throw.
        ZipInputStream(source, Charsets.ISO_8859_1).use { zip ->
            val budget = DecodeBudget(limits)
            var entry = zip.nextOrNull()

            while (entry != null) {
                budget.startEntry()

                val decoded = readEntry(zip = zip, entry = entry, budget = budget, buffer = buffer, isKept = isKept)

                if (decoded != null) {
                    names += decoded.name

                    if (decoded.bytes != null) entries[decoded.name] = decoded.bytes
                }

                entry = zip.nextOrNull()
            }
        }

        return Contents(names = names.toList(), entries = entries)
    }

    private fun requireZipHeader(source: BufferedInputStream) {
        source.mark(ZIP_MAGIC_SIZE)

        if (source.read() != ZIP_FIRST || source.read() != ZIP_SECOND) throw IOException("Not a zip archive")

        source.reset()
    }

    // A name marked as UTF-8 that is not is a broken archive, not an error of the program.
    private fun ZipInputStream.nextOrNull(): ZipEntry? =
        try {
            nextEntry
        } catch (error: IllegalArgumentException) {
            throw IOException("The CBZ archive has an unreadable file name", error)
        }

    private fun readEntry(
        zip: ZipInputStream,
        entry: ZipEntry,
        budget: DecodeBudget,
        buffer: ByteArray,
        isKept: (String) -> Boolean,
    ): DecodedEntry? {
        val name = entry.name.substringAfterLast('/').substringAfterLast('\\')
        val isFile = isFile(entry, name)
        val output =
            if (isFile && isKept(name)) {
                val upperBound = minOf(a = budget.limits.maxEntryBytes, b = MAX_OUTPUT_INITIAL_BYTES).coerceAtLeast(0L)
                val initialCapacity = entry.size.coerceIn(minimumValue = 0L, maximumValue = upperBound).toInt()

                ByteArrayOutputStream(initialCapacity)
            } else {
                null
            }

        var read = zip.read(buffer)

        while (read >= 0) {
            if (read > 0) {
                budget.addBytes(count = read, isCounted = output != null || !isFile)
                output?.write(buffer, 0, read)
            }

            read = zip.read(buffer)
        }

        return if (isFile) DecodedEntry(name = name, bytes = output?.toByteArray()) else null
    }

    private fun isFile(
        entry: ZipEntry,
        name: String,
    ): Boolean = !entry.isDirectory && name.isNotEmpty() && name != "." && name != ".."
}
