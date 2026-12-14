@file:Suppress("MissingUseCall") // Streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

internal class ZipPages private constructor(
    private val zip: ZipFile,
    private val entries: Map<String, ZipEntry>,
) : ChapterPages {
    override val names: List<String> by lazy {
        val images = entries.values.filter { entry -> ImageFiles.isImage(entry.name) { zip.getInputStream(entry) } }

        images.map { it.name }.sortedWith(NaturalIgnoreCase)
    }

    override fun open(name: String): InputStream? = entries[name]?.let { bounded(it) }

    override fun openMetadata(fileName: String): InputStream? {
        val entry =
            entries.values.firstOrNull { candidate ->
                candidate.name
                    .substringAfterLast('/')
                    .substringAfterLast('\\')
                    .equals(fileName, ignoreCase = true)
            }

        return entry?.let { bounded(it) }
    }

    override fun close() {
        zip.close()
    }

    private fun bounded(entry: ZipEntry): InputStream? =
        if (entry.size > LocalLimits.IMAGE_BYTES) {
            null
        } else {
            orNullOnBadFile { BoundedInputStream(zip.getInputStream(entry), LocalLimits.IMAGE_BYTES) }
        }

    companion object {
        /** ISO-8859-1 never rejects a name, so one odd entry does not make a whole CBZ unreadable. */
        fun open(file: File): ZipPages? {
            val zip = orNullOnBadFile { ZipFile(file, Charsets.ISO_8859_1) } ?: return null
            val entries = orNullOnBadFile { index(zip) }

            if (entries == null) {
                zip.close()
            }

            return entries?.let { ZipPages(zip, it) }
        }

        private fun index(zip: ZipFile): Map<String, ZipEntry>? {
            val all =
                zip
                    .entries()
                    .asSequence()
                    .take(LocalLimits.ARCHIVE_ENTRIES + 1)
                    .toList()

            return if (all.size > LocalLimits.ARCHIVE_ENTRIES) {
                null
            } else {
                all.filter { !it.isDirectory && isSafeRelativePath(it.name) }.associateBy { it.name }
            }
        }
    }
}
