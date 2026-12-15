@file:Suppress("MissingUseCall") // Archives and streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

private const val BYTE_MASK = 0xFF
private const val BITS_PER_BYTE = 8
private const val SHORT_BYTES = 2
private const val INT_BYTES = 4

internal class BytesArchive private constructor(
    private val bytes: ByteArray,
    private val indexed: Map<String, CentralEntry>,
    private val centralDirectoryOffset: Int,
) : EpubArchive {
    private data class CentralEntry(
        val method: Int,
        val flags: Int,
        val compressedSize: Long,
        val localHeaderOffset: Long,
    )

    override val names: Set<String>
        get() = indexed.keys

    override fun open(name: String): InputStream? {
        val entry = indexed[name] ?: return null

        if (entry.flags and ENCRYPTED_FLAG != 0) {
            invalidArchive("Entry is encrypted: $name")
        }

        val dataOffset = dataOffsetOf(name = name, entry = entry)
        val length = entry.compressedSize.toInt()
        val slice = ByteArrayInputStream(bytes, dataOffset, length)

        return when (entry.method) {
            METHOD_STORED -> slice
            METHOD_DEFLATED -> InflaterInputStream(slice, Inflater(true))
            else -> invalidArchive("Unsupported compression method ${entry.method} for $name")
        }
    }

    override fun close() = Unit

    private fun dataOffsetOf(
        name: String,
        entry: CentralEntry,
    ): Int {
        val centralEnd = centralDirectoryOffset.toLong()

        if (entry.localHeaderOffset > centralEnd - LOCAL_FILE_HEADER_SIZE) {
            invalidArchive("Invalid local header offset for $name")
        }

        val headerOffset = entry.localHeaderOffset.toInt()

        if (bytes.readUInt32(headerOffset) != LOCAL_FILE_HEADER_SIGNATURE) {
            invalidArchive("Invalid local header for $name")
        }

        val nameLength = bytes.readUInt16(headerOffset + LOCAL_NAME_LENGTH_OFFSET)
        val extraLength = bytes.readUInt16(headerOffset + LOCAL_EXTRA_LENGTH_OFFSET)
        val dataOffset = entry.localHeaderOffset + LOCAL_FILE_HEADER_SIZE + nameLength + extraLength
        val dataEnd = dataOffset + entry.compressedSize

        if (dataOffset > centralEnd || dataEnd > centralEnd) {
            invalidArchive("Entry data out of bounds for $name")
        }

        return dataOffset.toInt()
    }

    companion object {
        private const val END_OF_CENTRAL_DIRECTORY_SIGNATURE = 0x0605_4B50L
        private const val CENTRAL_DIRECTORY_SIGNATURE = 0x0201_4B50L
        private const val LOCAL_FILE_HEADER_SIGNATURE = 0x0403_4B50L
        private const val END_OF_CENTRAL_DIRECTORY_SIZE = 22
        private const val CENTRAL_DIRECTORY_HEADER_SIZE = 46
        private const val LOCAL_FILE_HEADER_SIZE = 30
        private const val MAX_COMMENT_SIZE = 65_535
        private const val ZIP64_SENTINEL_SHORT = 0xFFFF
        private const val ZIP64_SENTINEL_INT = 0xFFFF_FFFFL

        private const val DISK_NUMBER_OFFSET = 4
        private const val CENTRAL_DISK_OFFSET = 6
        private const val ENTRIES_ON_DISK_OFFSET = 8
        private const val TOTAL_ENTRIES_OFFSET = 10
        private const val CENTRAL_SIZE_OFFSET = 12
        private const val CENTRAL_OFFSET_OFFSET = 16
        private const val COMMENT_LENGTH_OFFSET = 20
        private const val FLAGS_OFFSET = 8
        private const val METHOD_OFFSET = 10
        private const val COMPRESSED_SIZE_OFFSET = 20
        private const val UNCOMPRESSED_SIZE_OFFSET = 24
        private const val NAME_LENGTH_OFFSET = 28
        private const val EXTRA_LENGTH_OFFSET = 30
        private const val FILE_COMMENT_LENGTH_OFFSET = 32
        private const val DISK_START_OFFSET = 34
        private const val LOCAL_HEADER_OFFSET = 42
        private const val LOCAL_NAME_LENGTH_OFFSET = 26
        private const val LOCAL_EXTRA_LENGTH_OFFSET = 28
        private const val ENCRYPTED_FLAG = 1
        private const val METHOD_STORED = 0
        private const val METHOD_DEFLATED = 8

        /** Reads the central directory without inflating any entry. */
        fun open(bytes: ByteArray): BytesArchive {
            val eocdOffset = findEndOfCentralDirectory(bytes)
            val diskNumber = bytes.readUInt16(eocdOffset + DISK_NUMBER_OFFSET)
            val centralDisk = bytes.readUInt16(eocdOffset + CENTRAL_DISK_OFFSET)
            val entriesOnDisk = bytes.readUInt16(eocdOffset + ENTRIES_ON_DISK_OFFSET)
            val totalEntries = bytes.readUInt16(eocdOffset + TOTAL_ENTRIES_OFFSET)
            val centralSize = bytes.readUInt32(eocdOffset + CENTRAL_SIZE_OFFSET)
            val centralOffset = bytes.readUInt32(eocdOffset + CENTRAL_OFFSET_OFFSET)

            if (diskNumber != 0 || centralDisk != 0 || entriesOnDisk != totalEntries) {
                invalidArchive("Multi-disk ZIP archives are not supported")
            }

            val hasZip64Sentinel =
                totalEntries == ZIP64_SENTINEL_SHORT ||
                    centralSize == ZIP64_SENTINEL_INT ||
                    centralOffset == ZIP64_SENTINEL_INT

            if (hasZip64Sentinel || totalEntries > LocalLimits.ARCHIVE_ENTRIES) {
                invalidArchive("ZIP64 and oversized archives are not supported")
            }

            if (centralOffset + centralSize > eocdOffset) {
                invalidArchive("Central directory is out of bounds")
            }

            return parseEntries(
                bytes = bytes,
                centralOffset = centralOffset.toInt(),
                centralSize = centralSize.toInt(),
                totalEntries = totalEntries,
            )
        }

        private fun findEndOfCentralDirectory(bytes: ByteArray): Int {
            val earliest =
                maxOf(
                    a = 0,
                    b = bytes.size - END_OF_CENTRAL_DIRECTORY_SIZE - MAX_COMMENT_SIZE,
                )
            var offset = bytes.size - END_OF_CENTRAL_DIRECTORY_SIZE

            while (offset >= earliest) {
                if (bytes.readUInt32(offset) == END_OF_CENTRAL_DIRECTORY_SIGNATURE) {
                    val commentLength = bytes.readUInt16(offset + COMMENT_LENGTH_OFFSET)
                    val end = offset.toLong() + END_OF_CENTRAL_DIRECTORY_SIZE + commentLength

                    if (end == bytes.size.toLong()) {
                        return offset
                    }
                }

                offset -= 1
            }

            invalidArchive("Not a zip archive")
        }

        private fun parseEntries(
            bytes: ByteArray,
            centralOffset: Int,
            centralSize: Int,
            totalEntries: Int,
        ): BytesArchive {
            val files = linkedMapOf<String, CentralEntry>()
            val centralEnd = centralOffset + centralSize
            var offset = centralOffset
            var parsed = 0

            while (offset < centralEnd) {
                parsed += 1

                if (parsed > totalEntries) {
                    invalidArchive("Central directory has more entries than declared")
                }

                offset =
                    parseEntry(
                        bytes = bytes,
                        offset = offset,
                        centralEnd = centralEnd,
                        files = files,
                    )
            }

            if (parsed != totalEntries) {
                invalidArchive("Central directory size does not match its entries")
            }

            return BytesArchive(bytes = bytes, indexed = files, centralDirectoryOffset = centralOffset)
        }

        private fun parseEntry(
            bytes: ByteArray,
            offset: Int,
            centralEnd: Int,
            files: MutableMap<String, CentralEntry>,
        ): Int {
            if (offset.toLong() + CENTRAL_DIRECTORY_HEADER_SIZE > centralEnd ||
                bytes.readUInt32(offset) != CENTRAL_DIRECTORY_SIGNATURE
            ) {
                invalidArchive("Invalid central directory entry")
            }

            val nameLength = bytes.readUInt16(offset + NAME_LENGTH_OFFSET)
            val extraLength = bytes.readUInt16(offset + EXTRA_LENGTH_OFFSET)
            val commentLength = bytes.readUInt16(offset + FILE_COMMENT_LENGTH_OFFSET)
            val next =
                offset.toLong() + CENTRAL_DIRECTORY_HEADER_SIZE + nameLength + extraLength + commentLength

            if (next > centralEnd) {
                invalidArchive("Central directory entry is out of bounds")
            }

            val rawName =
                String(
                    bytes = bytes,
                    offset = offset + CENTRAL_DIRECTORY_HEADER_SIZE,
                    length = nameLength,
                    charset = Charsets.UTF_8,
                )
            val name = rawName.replace(oldChar = '\\', newChar = '/')
            val compressedSize = bytes.readUInt32(offset + COMPRESSED_SIZE_OFFSET)
            val uncompressedSize = bytes.readUInt32(offset + UNCOMPRESSED_SIZE_OFFSET)
            val localHeaderOffset = bytes.readUInt32(offset + LOCAL_HEADER_OFFSET)
            val diskStart = bytes.readUInt16(offset + DISK_START_OFFSET)
            val hasZip64Field =
                compressedSize == ZIP64_SENTINEL_INT ||
                    uncompressedSize == ZIP64_SENTINEL_INT ||
                    localHeaderOffset == ZIP64_SENTINEL_INT

            if (hasZip64Field || diskStart != 0) {
                invalidArchive("ZIP64 entries are not supported")
            }

            if (!rawName.endsWith('/') && isSafeRelativePath(name)) {
                files[name] =
                    CentralEntry(
                        method = bytes.readUInt16(offset + METHOD_OFFSET),
                        flags = bytes.readUInt16(offset + FLAGS_OFFSET),
                        compressedSize = compressedSize,
                        localHeaderOffset = localHeaderOffset,
                    )
            }

            return next.toInt()
        }
    }
}

private fun ByteArray.readUInt16(offset: Int): Int {
    var value = 0

    for (index in 0 until SHORT_BYTES) {
        value = value or (this[offset + index].toInt() and BYTE_MASK shl BITS_PER_BYTE * index)
    }

    return value
}

private fun ByteArray.readUInt32(offset: Int): Long {
    var value = 0L

    for (index in 0 until INT_BYTES) {
        value = value or (this[offset + index].toLong() and BYTE_MASK.toLong() shl BITS_PER_BYTE * index)
    }

    return value
}

private fun invalidArchive(message: String): Nothing = throw IOException(message)
