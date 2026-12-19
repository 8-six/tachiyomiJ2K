package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * A page's encoded image and its 1-based number, the one J2K puts in file names. Not a data class, which would
 * compare the array by reference.
 */
@Suppress("UseDataClass")
class PageImage(
    val number: Int,
    val bytes: ByteArray,
)
