package eu.kanade.tachiyomi.data.reader.page

/** The image formats a page can come in, read from the file's first bytes as J2K's ImageUtil.findImageType does. */
internal enum class PageImageType(
    val extension: String,
    val mimeType: String,
) {
    JPEG(extension = "jpg", mimeType = "image/jpeg"),
    PNG(extension = "png", mimeType = "image/png"),
    GIF(extension = "gif", mimeType = "image/gif"),
    WEBP(extension = "webp", mimeType = "image/webp"),
    AVIF(extension = "avif", mimeType = "image/avif"),
    HEIF(extension = "heif", mimeType = "image/heif"),
    JXL(extension = "jxl", mimeType = "image/jxl"),
    BMP(extension = "bmp", mimeType = "image/bmp"),
    ;

    companion object {
        private const val HEADER_BYTES = 12
        private const val BOX_TYPE_OFFSET = 4
        private const val BRAND_OFFSET = 8
        private const val TAG_LENGTH = 4
        private val JPEG_START = bytesOf(0xFF, 0xD8, 0xFF)
        private val PNG_START = bytesOf(0x89, 0x50, 0x4E, 0x47)
        private val JXL_CODESTREAM_START = bytesOf(0xFF, 0x0A)
        private val JXL_CONTAINER_START = bytesOf(0x00, 0x00, 0x00, 0x0C, 0x4A, 0x58)
        private val AVIF_BRANDS = setOf("avif", "avis")
        private val HEIF_BRANDS = setOf("heic", "heix", "mif1")

        /** Null when [bytes] is not one of the formats above, as J2K refuses to save what is "Not an image". */
        fun detect(bytes: ByteArray): PageImageType? {
            val header = bytes.copyOf(minOf(a = bytes.size, b = HEADER_BYTES))

            return entries.firstOrNull { type -> type.matches(header) }
        }

        private fun PageImageType.matches(header: ByteArray): Boolean {
            val brand = header.tagAt(BRAND_OFFSET)
            val isIsoMedia = header.tagAt(BOX_TYPE_OFFSET) == "ftyp"

            return when (this) {
                JPEG -> header.startsWith(JPEG_START)
                PNG -> header.startsWith(PNG_START)
                GIF -> header.tagAt(0) == "GIF8"
                WEBP -> header.tagAt(0) == "RIFF" && brand == "WEBP"
                AVIF -> isIsoMedia && brand in AVIF_BRANDS
                HEIF -> isIsoMedia && brand in HEIF_BRANDS
                JXL -> header.startsWith(JXL_CODESTREAM_START) || header.startsWith(JXL_CONTAINER_START)
                BMP -> header.tagAt(0)?.startsWith("BM") == true
            }
        }

        private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
            size >= prefix.size && prefix.indices.all { index -> this[index] == prefix[index] }

        private fun ByteArray.tagAt(offset: Int): String? =
            if (size >=
                offset + TAG_LENGTH
            ) {
                decodeToString(startIndex = offset, endIndex = offset + TAG_LENGTH)
            } else {
                null
            }

        private fun bytesOf(vararg values: Int): ByteArray = ByteArray(values.size) { index -> values[index].toByte() }
    }
}
