package eu.kanade.tachiyomi.novel.epub

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.data.cache.CoverCache
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.download.DownloadManager
import eu.kanade.tachiyomi.novel.NovelChapterFiles
import eu.kanade.tachiyomi.source.SourceManager
import eu.kanade.tachiyomi.util.system.ImageUtil
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// 8SIX -->

/** Exports downloaded novel chapters as one EPUB 3 book, with the entry's cover and details. */
class NovelEpubExporter(
    private val context: Context,
    private val downloadManager: DownloadManager = Injekt.get(),
    private val sourceManager: SourceManager = Injekt.get(),
    private val coverCache: CoverCache = Injekt.get(),
) {
    /** Writes [chapters] (in that order) to [uri]; returns how many were downloaded and exported. */
    fun export(
        manga: Manga,
        chapters: List<Chapter>,
        uri: Uri,
    ): Int {
        val source = sourceManager.getOrStub(manga.source)
        val bookChapters =
            chapters.mapNotNull { chapter ->
                val dir = downloadManager.findChapterDir(chapter, manga, source) ?: return@mapNotNull null
                val files = NovelChapterFiles.readEntries(dir)
                val html = files[NovelChapterFiles.CONTENT]?.toString(Charsets.UTF_8) ?: return@mapNotNull null
                val images =
                    files
                        .filterKeys { it != NovelChapterFiles.CONTENT }
                        .mapNotNull { (name, bytes) ->
                            val type = ImageUtil.findImageType { bytes.inputStream() }?.mime ?: return@mapNotNull null
                            name to NovelEpubWriter.Resource(bytes, type)
                        }.toMap()
                NovelEpubWriter.Chapter(chapter.name, html, images)
            }
        if (bookChapters.isEmpty()) return 0
        val cover =
            listOf(coverCache.getCustomCoverFile(manga), coverCache.getCoverFile(manga))
                .firstOrNull(File::exists)
                ?.readBytes()
                ?.let { bytes -> ImageUtil.findImageType { bytes.inputStream() }?.let { NovelEpubWriter.Resource(bytes, it.mime) } }
        val book =
            NovelEpubWriter.Book(
                title = manga.title,
                authors =
                    listOfNotNull(
                        manga.author,
                        manga.artist,
                    ).flatMap { it.split(",") }.map(String::trim).filter(String::isNotEmpty).distinct(),
                description = manga.description,
                language = source.lang.takeIf { it.isNotBlank() && it != "all" && it != "other" } ?: "und",
                identifier = "urn:tachiyomi:${manga.source}:${manga.url.hashCode().toUInt()}",
                cover = cover,
                chapters = bookChapters,
                modified =
                    SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss'Z'",
                        Locale.US,
                    ).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date()),
            )
        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open $uri")
        output.use { NovelEpubWriter.write(book, it) }
        return bookChapters.size
    }
}
// 8SIX <--
