@file:Suppress(
    "DEPRECATION",
    "MissingUseCall",
) // chapter_number and scanlator are deprecated in the ABI but still read by the host. Pages are closed by use.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import java.io.IOException

internal const val SECTION_SEPARATOR = '#'

/**
 * Chapters of a title. A title whose files are all EPUB books with text is a novel: one chapter per section, numbered
 * across the books. Any other title has one chapter per folder, ZIP, CBZ or EPUB file.
 *
 * [novelOverride] lets the host keep a content type the user chose: it returns null to detect the type.
 */
internal class LocalChapters(
    private val roots: LocalRoots,
    private val strings: LocalSourceStrings,
    private val novelOverride: (SManga) -> Boolean?,
) {
    /** The chapter files of a title: the first root that holds a name wins. */
    fun files(manga: SManga): List<LocalFile> =
        roots.children(manga.url).filter { LocalFormat.detect(it) != null }.distinctBy { it.name }

    /**
     * Newest first: highest number first, then name in natural order. A book that cannot be read now fails the whole
     * list: a list without its sections would remove those chapters, and their history, from the library.
     */
    @Throws(IOException::class)
    fun list(
        manga: SManga,
        files: List<LocalFile> = files(manga),
    ): List<SChapter> =
        if (novelOverride(manga) ?: detectNovel(files) ?: throw unreadable(firstBook(files))) {
            novelChapters(manga, files.filter { it.extension.equals("epub", ignoreCase = true) }).asReversed()
        } else {
            val order =
                compareByDescending<SChapter> { it.chapter_number }
                    .then(compareByDescending(NaturalIgnoreCase) { it.name })

            files.map { comicChapter(manga, it) }.sortedWith(order)
        }

    fun isNovel(
        manga: SManga,
        files: List<LocalFile> = files(manga),
    ): Boolean = novelOverride(manga) ?: (detectNovel(files) == true)

    // Null when the book that decides cannot be read.
    private fun detectNovel(files: List<LocalFile>): Boolean? {
        val hasOnlyBooks =
            files.isNotEmpty() && files.all { !it.isDirectory && it.extension.equals("epub", ignoreCase = true) }

        return if (hasOnlyBooks) {
            firstBook(files).asDiskFile()?.let { EpubBook.open(it) }?.use { it.isProtected || it.isBook() }
        } else {
            false
        }
    }

    private fun unreadable(file: LocalFile) = IOException(strings.unreadableBook(file.name))

    private fun comicChapter(
        manga: SManga,
        file: LocalFile,
    ): SChapter {
        val chapter = SChapter.create()

        chapter.url = "${manga.url}/${file.name}"
        chapter.name = if (file.isDirectory) file.name else file.nameWithoutExtension
        chapter.date_upload = file.lastModified

        when (val format = LocalFormat.detect(file)) {
            is LocalFormat.Epub -> chapter.fillFromEpub(format.file)
            is LocalFormat.Directory, is LocalFormat.Zip, is LocalFormat.Rar -> chapter.fillFromComicInfo(format)
            null -> Unit
        }

        ChapterNumbers.parse(chapter, manga)

        return chapter
    }

    private fun SChapter.fillFromComicInfo(format: LocalFormat) {
        readComicInfo(format)?.let { applyComicInfo(it) }
    }

    private fun SChapter.fillFromEpub(file: LocalFile) {
        val meta = file.asDiskFile()?.let { EpubBook.open(it) }?.use { it.metadata } ?: return

        meta.title?.let { name = it }
        (meta.publisher ?: meta.authors.firstOrNull())?.let { scanlator = it }
        meta.date?.let { parseEpubDate(it) }?.let { date_upload = it }
    }

    private fun readComicInfo(format: LocalFormat): ComicInfo? {
        val bytes =
            when {
                format.file.diskFile != null || format is LocalFormat.Directory -> readMetadata(format)

                format is LocalFormat.Zip -> format.file.readZipEntry(COMIC_INFO_FILE)

                // A RAR in a picked folder would be copied whole for one entry; its number comes from its name.
                else -> null
            }

        return bytes?.let { ComicInfoParser.parse(it) }
    }

    private fun readMetadata(format: LocalFormat): ByteArray? =
        format.openPages()?.use { pages ->
            pages.openMetadata(COMIC_INFO_FILE)?.use { input ->
                orNullOnBadFile { input.readAtMost(LocalLimits.METADATA_BYTES) }
            }
        }

    private fun novelChapters(
        manga: SManga,
        files: List<LocalFile>,
    ): List<SChapter> {
        var number = 0
        val chapters = mutableListOf<SChapter>()

        for (file in files.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })) {
            val url = "${manga.url}/${file.name}"
            val book = file.asDiskFile()?.let { EpubBook.open(it) } ?: throw unreadable(file)
            val title = book.metadata.title ?: file.nameWithoutExtension
            val volume = title.takeIf { files.size > 1 }
            val sections = if (book.isProtected) emptyList() else book.sections

            if (sections.isEmpty()) {
                chapters +=
                    novelChapter(
                        url = "$url$SECTION_SEPARATOR",
                        name = title,
                        volume = null,
                        number = ++number,
                        file = file,
                    )
            }

            sections.forEachIndexed { index, section ->
                val name = section.title ?: strings.novelSection(index + 1)

                chapters +=
                    novelChapter(
                        url = "$url$SECTION_SEPARATOR${section.path}",
                        name = name,
                        volume = volume,
                        number = ++number,
                        file = file,
                    )
            }

            book.close()
        }

        return chapters
    }
}

private fun firstBook(files: List<LocalFile>): LocalFile = files.minBy { it.name.lowercase() }

private fun novelChapter(
    url: String,
    name: String,
    volume: String?,
    number: Int,
    file: LocalFile,
): SChapter {
    val chapter = SChapter.create()

    chapter.url = url
    chapter.name = name
    chapter.scanlator = volume
    chapter.chapter_number = number.toFloat()
    chapter.date_upload = file.lastModified

    return chapter
}
