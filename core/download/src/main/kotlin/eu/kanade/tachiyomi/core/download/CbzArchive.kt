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
    fun decode(archive: ByteArray): Map<String, ByteArray> {
        if (archive.size < ZIP_MAGIC_SIZE || archive[0].toInt() != ZIP_FIRST || archive[1].toInt() != ZIP_SECOND) {
            throw IOException("Not a zip archive")
        }

        val entries = sortedMapOf<String, ByteArray>()

        ZipInputStream(ByteArrayInputStream(archive)).use { zip ->
            generateSequence { zip.nextEntry }
                .filterNot { entry -> entry.isDirectory }
                .forEach { entry ->
                    val name = entry.name.substringAfterLast('/').substringAfterLast('\\')

                    if (name.isNotEmpty() && name != "." && name != "..") {
                        entries[name] = zip.readBytes()
                    }
                }
        }

        return entries
    }
}
