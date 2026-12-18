package eu.kanade.tachiyomi.data.reader.page

/**
 * A page ready to write: its file name, its MIME type and its encoded bytes. Not a data class, which would compare
 * the array by reference.
 */
@Suppress("UseDataClass")
internal class PageFile(
    val name: String,
    val mimeType: String,
    val bytes: ByteArray,
)
