@file:Suppress("MissingUseCall") // Streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import com.github.junrar.Archive
import com.github.junrar.rarfile.FileHeader
import java.io.File
import java.io.InputStream

internal class RarPages private constructor(
    private val archive: Archive,
    private val entries: Map<String, FileHeader>,
) : ChapterPages {
    override val names: List<String> by lazy {
        val images = entries.values.filter { header -> ImageFiles.isImage(header.fileName) { stream(header) } }

        images.map { it.fileName }.sortedWith(NaturalIgnoreCase)
    }

    override fun open(name: String): InputStream? = entries[name]?.let(::bounded)

    override fun openMetadata(fileName: String): InputStream? {
        val header =
            entries.values.firstOrNull { candidate ->
                candidate.fileName
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .equals(fileName, ignoreCase = true)
            }

        return header?.let(::bounded)
    }

    override fun close() {
        archive.close()
    }

    private fun stream(header: FileHeader): InputStream = archive.getInputStream(header)

    private fun bounded(header: FileHeader): InputStream? =
        if (header.fullUnpackSize > LocalLimits.IMAGE_BYTES) {
            null
        } else {
            orNullOnBadFile { BoundedInputStream(stream(header), LocalLimits.IMAGE_BYTES) }
        }

    companion object {
        /** Encrypted entries are skipped: there is no password to ask for. */
        fun open(file: File): RarPages? {
            val archive = orNullOnBadFile { Archive(file) } ?: return null
            val headers = archive.fileHeaders
            val isTooLarge = headers.size > LocalLimits.ARCHIVE_ENTRIES

            if (isTooLarge) {
                archive.close()
            }

            return if (isTooLarge) null else RarPages(archive, index(headers))
        }

        private fun index(headers: List<FileHeader>): Map<String, FileHeader> =
            headers
                .filter { !it.isDirectory && !it.isEncrypted && isSafeRelativePath(it.fileName) }
                .associateBy { it.fileName }
    }
}
