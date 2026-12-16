package eu.kanade.tachiyomi.core.novel.epub

import eu.kanade.tachiyomi.core.novel.document.ChapterHtml
import eu.kanade.tachiyomi.core.novel.document.ProtectedChapter
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest

/**
 * Local EPUB books. A local entry whose files are EPUB books is a novel: each section of each book is a chapter
 * (`folder/file.epub#section`), named from the table of contents, so the novel reader loads one section at a time and
 * the next volume follows the last section of the previous one.
 */
object LocalEpubBooks {
    const val SECTION_SEPARATOR = '#'

    /**
     * Whether a local entry is a novel: all of its [files] are EPUB books and the first one reads as a book, or is a
     * DRM book (refused when read). A first book that cannot be opened makes the entry a manga, the J2K default.
     */
    fun isNovel(files: List<File>): Boolean {
        if (files.isEmpty() || files.any { it.isDirectory || !it.extension.equals("epub", ignoreCase = true) }) {
            return false
        }

        val first = files.minBy { it.name.lowercase() }

        return try {
            NovelEpub(first).use { it.isProtected || it.isBook() }
        } catch (_: IOException) {
            false
        }
    }

    /**
     * Chapters of the books in [files] (sorted by name), numbered from 1 across books, newest first like the other
     * local chapters. [sectionName] names a section without a title in the table of contents, from its 1-based index.
     */
    fun chapters(
        entryUrl: String,
        files: List<File>,
        sectionName: (Int) -> String,
    ): List<LocalEpubChapter> {
        var number = 0
        val chapters = mutableListOf<LocalEpubChapter>()

        files.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }).forEach { file ->
            val url = "$entryUrl/${file.name}"

            try {
                NovelEpub(file).use { book ->
                    val volume = book.metadata.title ?: file.nameWithoutExtension

                    if (book.isProtected || book.sections.isEmpty()) {
                        chapters +=
                            LocalEpubChapter(
                                url = "$url$SECTION_SEPARATOR",
                                name = volume,
                                volume = null,
                                number = ++number,
                                dateModified = file.lastModified(),
                            )
                    } else {
                        book.sections.forEachIndexed { index, section ->
                            chapters +=
                                LocalEpubChapter(
                                    url = "$url$SECTION_SEPARATOR${section.path}",
                                    name = section.title ?: sectionName(index + 1),
                                    volume = volume.takeIf { files.size > 1 },
                                    number = ++number,
                                    dateModified = file.lastModified(),
                                )
                        }
                    }
                }
            } catch (_: IOException) {
                // An unreadable book still gets one chapter, so opening it shows the read error.
                chapters +=
                    LocalEpubChapter(
                        url = "$url$SECTION_SEPARATOR",
                        name = file.nameWithoutExtension,
                        volume = null,
                        number = ++number,
                        dateModified = file.lastModified(),
                    )
            }
        }

        return chapters.asReversed()
    }

    /**
     * The HTML of a section. Its images and embedded fonts are extracted under [cacheDir] and granted as local
     * resources. Refuses DRM books with [ProtectedChapter].
     */
    fun readSection(
        file: File,
        sectionPath: String,
        cacheDir: File,
    ): ChapterHtml =
        NovelEpub(file).use { book ->
            if (book.isProtected) throw ProtectedChapter()

            if (sectionPath.isEmpty()) throw FileNotFoundException("No section in ${file.name}")

            val images = File(cacheDir, "novel_epub/" + hashKey(file.absolutePath + file.lastModified()))
            val fonts = File(images, "fonts")
            val resources = mutableSetOf<String>()
            val html =
                book.readSection(
                    path = sectionPath,
                    imageUri = { path ->
                        val extension =
                            path.substringAfterLast(delimiter = '.', missingDelimiterValue = "img").take(n = 5)

                        extract(File(images, hashKey(path) + "." + extension), resources) { book.readBytes(path) }
                    },
                    fontUri = { path ->
                        val target = File(fonts, hashKey(path) + "." + fontExtension(path))

                        extract(target, resources) {
                            book.readBytes(path)?.let { bytes ->
                                NovelEpubFonts.deobfuscate(
                                    bytes = bytes,
                                    algorithm = book.fontAlgorithm(path).orEmpty(),
                                    uniqueIdentifier = book.uniqueIdentifier,
                                )
                            }
                        }
                    },
                )

            ChapterHtml(html, localResources = resources)
        }

    private fun extract(
        target: File,
        resources: MutableSet<String>,
        read: () -> ByteArray?,
    ): String? {
        val isWritten = target.exists() || writeThroughTemporaryFile(target, read)

        return if (isWritten) target.toURI().toASCIIString().also { resources += it } else null
    }

    // The temporary file keeps an interrupted extraction from leaving a truncated image or font that later reads would
    // trust.
    private fun writeThroughTemporaryFile(
        target: File,
        read: () -> ByteArray?,
    ): Boolean {
        val bytes = read() ?: return false

        target.parentFile.mkdirs()
        val partial = File(target.parentFile, target.name + ".tmp")

        partial.writeBytes(bytes)

        return partial.renameTo(target) || target.exists()
    }

    private fun fontExtension(path: String): String =
        path
            .substringAfterLast(delimiter = '.', missingDelimiterValue = "")
            .substringAfterLast(delimiter = '/')
            .filter { it.isLetterOrDigit() }
            .take(n = 5)
            .ifEmpty { "font" }

    private fun hashKey(value: String): String =
        MessageDigest
            .getInstance("MD5")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
