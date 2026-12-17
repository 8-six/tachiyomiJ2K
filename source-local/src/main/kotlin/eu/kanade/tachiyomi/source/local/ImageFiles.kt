package eu.kanade.tachiyomi.source.local

import java.io.IOException
import java.io.InputStream

private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "avif", "heif", "heic", "jxl", "jp2", "bmp")

private val HEIF_BRANDS = setOf("avif", "avis", "heic", "heix", "hevc", "mif1", "msf1")

private val JPEG = bytesOf(0xFF, 0xD8, 0xFF)

private val PNG = bytesOf(0x89, 0x50, 0x4E, 0x47)

private val JXL_CODESTREAM = bytesOf(0xFF, 0x0A)

private val JXL_BOX = bytesOf(0x00, 0x00, 0x00, 0x0C, 0x4A, 0x58, 0x4C, 0x20)

private val JP2_BOX = bytesOf(0x00, 0x00, 0x00, 0x0C, 0x6A, 0x50, 0x20, 0x20)

private val GIF = "GIF8".toByteArray(Charsets.ISO_8859_1)

private val RIFF = "RIFF".toByteArray(Charsets.ISO_8859_1)

private val WEBP = "WEBP".toByteArray(Charsets.ISO_8859_1)

private const val HEADER_SIZE = 16
private const val RIFF_FORMAT_OFFSET = 8
private const val BRAND_OFFSET = 8
private const val BRAND_LENGTH = 4

internal object ImageFiles {
    /** A known extension, or else the first bytes of the file: pages without a usable extension still load. */
    fun isImage(
        name: String,
        open: () -> InputStream?,
    ): Boolean = name.substringAfterLast('.', "").lowercase() in IMAGE_EXTENSIONS || sniff(open)

    private fun sniff(open: () -> InputStream?): Boolean {
        val header =
            try {
                open()?.use { it.readPrefix(HEADER_SIZE) }
            } catch (_: IOException) {
                null
            } ?: return false

        val isWebp = header.startsWith(RIFF) && header.hasAt(RIFF_FORMAT_OFFSET, WEBP)

        return header.startsWith(JPEG) ||
            header.startsWith(PNG) ||
            header.startsWith(GIF) ||
            header.startsWith(JXL_CODESTREAM) ||
            header.startsWith(JXL_BOX) ||
            header.startsWith(JP2_BOX) ||
            isWebp ||
            header.hasHeifBrand()
    }
}

private fun bytesOf(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }

private fun ByteArray.startsWith(prefix: ByteArray): Boolean = hasAt(0, prefix)

private fun ByteArray.hasAt(
    offset: Int,
    expected: ByteArray,
): Boolean = size >= offset + expected.size && expected.indices.all { this[offset + it] == expected[it] }

private fun ByteArray.hasHeifBrand(): Boolean =
    size >= BRAND_OFFSET + BRAND_LENGTH &&
        hasAt(BRAND_LENGTH, "ftyp".toByteArray(Charsets.ISO_8859_1)) &&
        copyOfRange(fromIndex = BRAND_OFFSET, toIndex = BRAND_OFFSET + BRAND_LENGTH).toString(Charsets.ISO_8859_1) in
        HEIF_BRANDS
