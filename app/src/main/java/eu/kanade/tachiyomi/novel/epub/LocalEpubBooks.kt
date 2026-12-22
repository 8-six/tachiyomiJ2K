package eu.kanade.tachiyomi.novel.epub

import android.content.Context
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.DatabaseHelper
import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.novel.document.ChapterHtml
import eu.kanade.tachiyomi.novel.document.ProtectedChapter
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.util.storage.DiskUtil
import timber.log.Timber
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File

// 8SIX -->

/**
 * Local EPUB books. A local entry whose files are EPUB books is a novel: each section of each book is a chapter
 * (`folder/file.epub#section`), named from the table of contents, so the novel reader loads one section at a time and the
 * next volume follows the last section of the previous one.
 */
object LocalEpubBooks {
    const val SECTION_SEPARATOR = '#'
    private const val LOCAL_SOURCE_ID = 0L

    /** The type of a local entry: novel when its files are all EPUB books (or DRM books, refused when read). */
    fun detectType(files: List<File>): Int {
        if (files.isEmpty() || files.any { it.isDirectory || !it.extension.equals("epub", true) }) return ContentType.MANGA
        val first = files.minBy { it.name.lowercase() }
        val book =
            runCatching { NovelEpub(first).use { it.isProtected || it.isBook() } }
                .onFailure { Timber.w(it, "Local EPUB: could not inspect %s", first.name) }
                .getOrDefault(false)
        return if (book) ContentType.NOVEL else ContentType.MANGA
    }

    /**
     * The type to use for [manga]: its locked choice, or the detected one. Saves a new detected type on the entry.
     */
    fun typeFor(
        manga: SManga,
        files: List<File>,
    ): Int {
        // Refreshes pass a copy of the entry: read its saved type
        val entry =
            (manga as? Manga)?.takeIf { it.id != null }
                ?: runCatching { Injekt.get<DatabaseHelper>().getManga(manga.url, LOCAL_SOURCE_ID).executeAsBlocking() }.getOrNull()
        if (entry != null && entry.contentTypeLocked) return entry.contentType
        val type = detectType(files)
        Timber.d("Local EPUB: %s is %s (saved %s, id %s)", manga.url, type, entry?.contentType, entry?.id)
        if (manga is Manga) manga.contentType = type
        if (entry?.id != null && entry.contentType != type) {
            entry.contentType = type
            save(entry)
        }
        return type
    }

    /** Saves the content type of [manga] and whether it was chosen by hand. */
    fun save(manga: Manga) {
        val id = manga.id ?: return
        Injekt
            .get<DatabaseHelper>()
            .openHelper.writableDatabase
            .execSQL(
                "UPDATE mangas SET content_type = ?, content_type_locked = ? WHERE _id = ?",
                arrayOf<Any>(manga.contentType, if (manga.contentTypeLocked) 1 else 0, id),
            )
    }

    /**
     * Chapters of the books in [files] (sorted by name), numbered from 1 across books. Returned newest first, like the
     * other local chapters.
     */
    fun chapters(
        context: Context,
        mangaUrl: String,
        files: List<File>,
    ): List<SChapter> {
        var number = 0
        val chapters = mutableListOf<SChapter>()
        files.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }).forEach { file ->
            val url = "$mangaUrl/${file.name}"
            runCatching {
                NovelEpub(file).use { book ->
                    val volume = book.metadata.title ?: file.nameWithoutExtension
                    if (book.isProtected || book.sections.isEmpty()) {
                        chapters += chapter("$url$SECTION_SEPARATOR", volume, null, ++number, file)
                        return@use
                    }
                    book.sections.forEachIndexed { index, section ->
                        val name = section.title ?: context.getString(R.string.novel_section_n, index + 1)
                        chapters += chapter("$url$SECTION_SEPARATOR${section.path}", name, volume.takeIf { files.size > 1 }, ++number, file)
                    }
                }
            }.onFailure {
                Timber.w(it, "Local EPUB: could not read %s", file.name)
                chapters += chapter("$url$SECTION_SEPARATOR", file.nameWithoutExtension, null, ++number, file)
            }
        }
        return chapters.asReversed()
    }

    private fun chapter(
        url: String,
        name: String,
        volume: String?,
        number: Int,
        file: File,
    ) = SChapter.create().apply {
        this.url = url
        this.name = name
        scanlator = volume
        chapter_number = number.toFloat()
        date_upload = file.lastModified()
    }

    /** The HTML of a section; its images are copied to the cache. Refuses DRM books. */
    fun readSection(
        context: Context,
        file: File,
        sectionPath: String,
    ): String = readDocumentInput(context, file, sectionPath).html

    internal fun readDocumentInput(
        context: Context,
        file: File,
        sectionPath: String,
    ): ChapterHtml =
        NovelEpub(file).use { book ->
            if (book.isProtected) throw ProtectedChapter()
            if (sectionPath.isEmpty()) throw Exception(context.getString(R.string.chapter_not_found))
            val images = File(context.cacheDir, "novel_epub/" + DiskUtil.hashKeyForDisk(file.absolutePath + file.lastModified()))
            // Embedded fonts are extracted next to the images, under fonts/
            val fonts = File(images, "fonts")
            val resources = mutableSetOf<String>()
            val html =
                book.readSection(
                    sectionPath,
                    image@{ path ->
                        val target =
                            File(images, DiskUtil.hashKeyForDisk(path) + "." + path.substringAfterLast('.', "img").take(5))
                        if (!target.exists()) {
                            val bytes = book.readBytes(path) ?: return@image null
                            images.mkdirs()
                            target.writeBytes(bytes)
                        }
                        target.toURI().toASCIIString().also { resources += it }
                    },
                    font@{ path ->
                        val extension =
                            path
                                .substringAfterLast('.', "")
                                .substringAfterLast('/')
                                .filter { it.isLetterOrDigit() }
                                .take(5)
                                .ifEmpty { "font" }
                        val target = File(fonts, DiskUtil.hashKeyForDisk(path) + "." + extension)
                        if (!target.exists()) {
                            val bytes = book.readBytes(path) ?: return@font null
                            val decoded =
                                NovelEpubFonts.deobfuscate(bytes, book.fontAlgorithm(path) ?: "", book.uniqueIdentifier)
                            fonts.mkdirs()
                            target.writeBytes(decoded)
                        }
                        target.toURI().toASCIIString().also { resources += it }
                    },
                )
            ChapterHtml(html, localResources = resources)
        }
}
// 8SIX <--
