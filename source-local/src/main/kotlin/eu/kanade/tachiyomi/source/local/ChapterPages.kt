package eu.kanade.tachiyomi.source.local

import java.io.Closeable
import java.io.InputStream

/** The images of one chapter file, open until [close]. Reads that fail return null instead of throwing. */
interface ChapterPages : Closeable {
    /** Image names in natural reading order. */
    val names: List<String>

    /** The image that stands for the chapter. */
    val coverName: String?
        get() = names.firstOrNull()

    fun open(name: String): InputStream?

    /** A non-image file of the chapter, such as ComicInfo.xml, matched by file name in any folder. */
    fun openMetadata(fileName: String): InputStream? = null
}
