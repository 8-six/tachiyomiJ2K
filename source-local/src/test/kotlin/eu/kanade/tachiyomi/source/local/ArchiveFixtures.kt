@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

val PNG_BYTES = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)

fun writeZip(
    file: File,
    entries: Map<String, ByteArray>,
): File {
    file.parentFile?.mkdirs()

    ZipOutputStream(file.outputStream()).use { zip ->
        for ((name, bytes) in entries) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
    }

    return file
}

fun writeZip(
    file: File,
    vararg names: String,
): File = writeZip(file, names.associateWith { PNG_BYTES })

private const val CENTRAL_SIZE_OFFSET = 24
private const val DECLARED_SIZE = 4096

/** A one-entry ZIP that inflates to [size] zero bytes while its central directory declares only a few KiB. */
fun writeBombZip(
    file: File,
    entry: String,
    size: Long,
): File {
    val chunk = ByteArray(1 shl 20)

    ZipOutputStream(file.outputStream()).use { zip ->
        zip.putNextEntry(ZipEntry(entry))
        var written = 0L

        while (written < size) {
            val length = minOf(chunk.size.toLong(), size - written).toInt()

            zip.write(chunk, 0, length)
            written += length
        }

        zip.closeEntry()
    }

    return declareSmallSizes(file)
}

/** Rewrites the uncompressed size of every central directory entry to a few KiB, as a hostile archive would. */
fun declareSmallSizes(file: File): File {
    val bytes = file.readBytes()

    for (i in 0..bytes.size - 4) {
        if (bytes.startsCentralEntryAt(i)) {
            bytes[i + CENTRAL_SIZE_OFFSET] = (DECLARED_SIZE and 0xFF).toByte()
            bytes[i + CENTRAL_SIZE_OFFSET + 1] = (DECLARED_SIZE shr 8).toByte()
            bytes[i + CENTRAL_SIZE_OFFSET + 2] = 0
            bytes[i + CENTRAL_SIZE_OFFSET + 3] = 0
        }
    }

    file.writeBytes(bytes)

    return file
}

private fun ByteArray.startsCentralEntryAt(index: Int): Boolean =
    this[index] == 0x50.toByte() && this[index + 1] == 0x4B.toByte() &&
        this[index + 2] == 1.toByte() && this[index + 3] == 2.toByte()

class EpubSection(
    val title: String,
    val body: String,
)

fun text(length: Int = 300): String = "word ".repeat(length / 5)

fun writeEpub(
    file: File,
    title: String? = "Book",
    creators: List<String> = listOf("Author One"),
    description: String? = null,
    publisher: String? = null,
    date: String? = null,
    sections: List<EpubSection> = listOf(EpubSection("Chapter One", "<p>${text()}</p>")),
    cover: ByteArray? = null,
    ncx: Boolean = false,
    extra: Map<String, ByteArray> = emptyMap(),
    separator: Char = '/',
): File {
    val metadata =
        buildString {
            title?.let { append("<dc:title>$it</dc:title>") }
            creators.forEach { append("<dc:creator>$it</dc:creator>") }
            description?.let { append("<dc:description>$it</dc:description>") }
            publisher?.let { append("<dc:publisher>$it</dc:publisher>") }
            date?.let { append("<dc:date>$it</dc:date>") }
            append("<dc:language>en</dc:language>")

            if (cover != null) append("<meta name=\"cover\" content=\"cover-img\"/>")
        }

    val manifest =
        buildString {
            if (ncx) {
                append("<item id=\"ncx\" href=\"toc.ncx\" media-type=\"application/x-dtbncx+xml\"/>")
            } else {
                append("<item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>")
            }

            sections.indices.forEach {
                append("<item id=\"s$it\" href=\"s$it.xhtml\" media-type=\"application/xhtml+xml\"/>")
            }

            if (cover != null) append("<item id=\"cover-img\" href=\"images/cover.png\" media-type=\"image/png\"/>")
        }

    val spine = sections.indices.joinToString("") { "<itemref idref=\"s$it\"/>" }
    val opf =
        """<?xml version="1.0" encoding="UTF-8"?>
        <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">
        <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">$metadata</metadata>
        <manifest>$manifest</manifest>
        <spine${if (ncx) " toc=\"ncx\"" else ""}>$spine</spine>
        </package>"""
    val container =
        """<?xml version="1.0"?><container xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
        <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
        </container>"""
    val entries = linkedMapOf<String, ByteArray>()

    entries["META-INF/container.xml"] = container.toByteArray()
    entries["OEBPS/content.opf"] = opf.toByteArray()

    if (ncx) {
        val points =
            sections
                .mapIndexed { i, section ->
                    "<navPoint id=\"p$i\"><navLabel><text>${section.title}</text></navLabel><content src=\"s$i.xhtml\"/></navPoint>"
                }.joinToString("")

        entries["OEBPS/toc.ncx"] = "<ncx><navMap>$points</navMap></ncx>".toByteArray()
    } else {
        val items =
            sections.mapIndexed { i, section -> "<li><a href=\"s$i.xhtml\">${section.title}</a></li>" }.joinToString("")

        entries["OEBPS/nav.xhtml"] =
            "<html><body><nav epub:type=\"toc\"><ol>$items</ol></nav></body></html>".toByteArray()
    }

    sections.forEachIndexed { i, section ->
        entries["OEBPS/s$i.xhtml"] = "<html><body>${section.body}</body></html>".toByteArray()
    }

    cover?.let { entries["OEBPS/images/cover.png"] = it }
    entries += extra

    return writeZip(file, entries.mapKeys { it.key.replace('/', separator) })
}

fun comicEpub(
    file: File,
    pages: Int,
    title: String? = null,
    publisher: String? = null,
): File =
    writeEpub(
        file = file,
        title = title,
        publisher = publisher,
        sections = (1..pages).map { EpubSection("Page $it", "<img src=\"images/p$it.png\"/>") },
        extra = (1..pages).associate { "OEBPS/images/p$it.png" to PNG_BYTES },
    )

private val RAR_MARKER = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00)

private const val RAR_BLOCK_PREFIX = 7
private const val RAR_MAIN_RESERVED = 6
private const val RAR_TYPE_MAIN = 0x73
private const val RAR_TYPE_FILE = 0x74
private const val RAR_FLAG_HAS_DATA = 0x8000
private const val RAR_FLAG_ENCRYPTED = 0x04
private const val RAR_HOST_OS_UNIX = 3
private const val RAR_UNPACK_VERSION = 20
private const val RAR_METHOD_STORE = 0x30

/** A RAR 4 archive that stores the entries uncompressed; no RAR writer is available on the JVM. */
fun writeRar(
    file: File,
    entries: Map<String, ByteArray>,
    encrypted: Boolean = false,
): File {
    val out = ByteArrayOutputStream()

    out.write(RAR_MARKER)
    out.writeBlock(RAR_TYPE_MAIN, 0, ByteArray(RAR_MAIN_RESERVED))

    for ((name, bytes) in entries) {
        val nameBytes = name.toByteArray()
        val crc = CRC32().apply { update(bytes) }.value
        val body = ByteArrayOutputStream()

        body.writeLe(bytes.size.toLong(), 4)
        body.writeLe(bytes.size.toLong(), 4)
        body.write(RAR_HOST_OS_UNIX)
        body.writeLe(crc, 4)
        body.writeLe(0, 4)
        body.write(RAR_UNPACK_VERSION)
        body.write(RAR_METHOD_STORE)
        body.writeLe(nameBytes.size.toLong(), 2)
        body.writeLe(0, 4)
        body.write(nameBytes)

        val flags = RAR_FLAG_HAS_DATA or if (encrypted) RAR_FLAG_ENCRYPTED else 0

        out.writeBlock(RAR_TYPE_FILE, flags, body.toByteArray())
        out.write(bytes)
    }

    file.parentFile?.mkdirs()
    file.writeBytes(out.toByteArray())

    return file
}

fun writeRar(
    file: File,
    vararg names: String,
): File = writeRar(file, names.associateWith { PNG_BYTES })

private fun ByteArrayOutputStream.writeBlock(
    type: Int,
    flags: Int,
    body: ByteArray,
) {
    val header = ByteArrayOutputStream()

    header.write(type)
    header.writeLe(flags.toLong(), 2)
    header.writeLe((RAR_BLOCK_PREFIX + body.size).toLong(), 2)
    header.write(body)

    val crc = CRC32().apply { update(header.toByteArray()) }.value and 0xFFFF

    writeLe(crc, 2)
    write(header.toByteArray())
}

private fun ByteArrayOutputStream.writeLe(
    value: Long,
    bytes: Int,
) {
    for (i in 0 until bytes) {
        write((value shr 8 * i and 0xFF).toInt())
    }
}
