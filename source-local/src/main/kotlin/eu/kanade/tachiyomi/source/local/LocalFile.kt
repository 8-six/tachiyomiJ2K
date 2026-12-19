package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.InputStream

/**
 * A file or folder of the local library. Folders on disk and folders picked with the system file picker both
 * implement it, so the source reads them the same way without Android types.
 */
interface LocalFile {
    val name: String

    val isDirectory: Boolean

    /** Epoch milliseconds, 0 when unknown. */
    val lastModified: Long

    /** What an image loader opens: an absolute path or a content uri. */
    val location: String

    /** The same file on disk, when it is one, so archives open in place. */
    val diskFile: File?
        get() = null

    /** The children; a folder that cannot be listed has none. */
    fun children(): List<LocalFile>

    fun child(name: String): LocalFile? = children().firstOrNull { it.name == name }

    /** Null when the file cannot be opened. The caller closes the stream. */
    fun openStream(): InputStream?

    /** A file on disk with the same bytes, for readers that need random access such as ZIP, RAR and EPUB. */
    fun asDiskFile(): File? = diskFile
}

internal val LocalFile.extension: String
    get() = name.substringAfterLast('.', missingDelimiterValue = "")

internal val LocalFile.nameWithoutExtension: String
    get() = name.substringBeforeLast('.')

/** The file at [relative] under this folder, or null when the path is unsafe or missing. */
internal fun LocalFile.resolveInside(relative: String): LocalFile? =
    if (isSafeRelativePath(relative)) {
        relative.split('/', '\\').fold(this as LocalFile?) { folder, segment -> folder?.child(segment) }
    } else {
        null
    }
