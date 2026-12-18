package eu.kanade.tachiyomi.data.reader

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.NovelDocument
import eu.kanade.tachiyomi.core.download.NovelOfflineChapter
import eu.kanade.tachiyomi.core.download.NovelTextFormat
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.core.download.OfflineRead
import eu.kanade.tachiyomi.core.download.OfflineReadFailure
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.source.local.EpubBook
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Reads chapters already downloaded to the device. A null result means the chapter has no downloaded artifact, the
 * work or chapter is not in the library, or the source directory name cannot be resolved because its source (local
 * source or installed extension/plugin) is missing; the caller may then use its local or remote source. An existing
 * artifact that fails is reported as an error and never falls back, matching the reader source policy.
 *
 * Finding a downloaded artifact requires a resolvable source directory name from the local source or an installed
 * extension/plugin, matching the migration relocator limitation.
 */
internal class OfflineReaderContent(
    private val reader: OfflineChapterReader,
    private val library: LibraryRepository,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val sourceNames: (Long) -> String?,
    private val images: NovelLocalImages,
) {
    suspend fun hasChapter(
        key: WorkKey,
        chapterPath: String,
    ): Boolean {
        val target = resolveTarget(key = key, chapterPath = chapterPath) ?: return false

        return withContext(ioDispatcher) { reader.hasChapter(target) }
    }

    suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>>? {
        val target = resolveTarget(key = key, chapterPath = chapterPath) ?: return null

        return withContext(ioDispatcher) {
            when (val read = reader.readManga(target)) {
                is OfflineRead.Failed -> offlineFailure(read.failure)
                is OfflineRead.Ready -> ChapterContentResult.Ready(read.value.pages.map { page -> page.name })
            }
        }
    }

    suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap>? {
        val target = resolveTarget(key = key, chapterPath = chapterPath) ?: return null

        return withContext(ioDispatcher) {
            when (val read = reader.readMangaPage(target = target, name = name)) {
                is OfflineRead.Failed -> offlineFailure(read.failure)
                is OfflineRead.Ready -> decodePageBitmap(read.value.bytes)
            }
        }
    }

    suspend fun novelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent>? {
        val target = resolveTarget(key = key, chapterPath = chapterPath) ?: return null

        return withContext(ioDispatcher) {
            when (val read = reader.readNovel(target)) {
                is OfflineRead.Failed -> offlineFailure(read.failure)
                is OfflineRead.Ready -> novelTextOf(chapter = read.value, chapterId = "${key.sourceId}:$chapterPath")
            }
        }
    }

    private suspend fun resolveTarget(
        key: WorkKey,
        chapterPath: String,
    ): DownloadTarget? {
        val sourceName = sourceNames(key.sourceId) ?: return null

        return library.chapterDownloadInfo(key = key, chapterPath = chapterPath)?.let { info ->
            DownloadTarget(
                work =
                    DownloadWork(
                        source = DownloadSource(id = key.sourceId, name = sourceName),
                        path = key.path,
                        title = info.workTitle,
                    ),
                chapter =
                    DownloadChapter(
                        path = chapterPath,
                        title = info.chapterTitle,
                        scanlator = null,
                        sourceOrder = info.sourceOrder,
                    ),
            )
        }
    }

    private fun <T> offlineFailure(failure: OfflineReadFailure): ChapterContentResult<T>? =
        when (failure) {
            is OfflineReadFailure.NotFound -> null
            is OfflineReadFailure.Incomplete -> failed(ChapterContentFailure.UNREADABLE)
            is OfflineReadFailure.PageMissing -> failed(ChapterContentFailure.PAGE_MISSING)
        }

    // A downloaded EPUB joins several sections, so only a single downloaded HTML page keeps its markup and images.
    private fun novelTextOf(
        chapter: NovelOfflineChapter,
        chapterId: String,
    ): ChapterContentResult<NovelChapterContent> {
        val document = chapter.document
        val text =
            when (document) {
                is NovelDocument.Text -> textOf(document)
                is NovelDocument.Epub -> epubText(document.bytes)
            }

        val html = (document as? NovelDocument.Text)?.takeIf { it.format == NovelTextFormat.HTML }?.text
        val resources = chapter.resources.associateBy { resource -> resource.name }

        // Downloaded images sit next to content.html, so their file names are their paths in the download.
        val readResource = { path: String -> resources[path]?.let(reader::readResourceBytes) }
        val localImages =
            html?.let { markup ->
                images.resolve(
                    html = markup,
                    chapterId = "$DOWNLOADED_PREFIX$chapterId",
                    documentPath = OfflineChapterReader.NOVEL_CONTENT_HTML,
                    read = readResource,
                )
            }

        return when (text) {
            is ChapterContentResult.Failed -> {
                text
            }

            is ChapterContentResult.Ready -> {
                ChapterContentResult.Ready(
                    NovelChapterContent(
                        text = text.content,
                        html = html,
                        localImages = localImages.orEmpty(),
                    ),
                )
            }
        }
    }

    private fun textOf(document: NovelDocument.Text): ChapterContentResult<String> =
        when (document.format) {
            NovelTextFormat.HTML -> {
                paragraphsText(paragraphs = htmlParagraphs(document.text))
            }

            NovelTextFormat.TEXT -> {
                val text = document.text.replace(oldValue = "\r\n", newValue = "\n").trim()

                if (text.isEmpty()) failed(ChapterContentFailure.EMPTY) else ChapterContentResult.Ready(text)
            }
        }

    private fun epubText(bytes: ByteArray): ChapterContentResult<String> =
        EpubBook.open(bytes)?.use { opened ->
            if (opened.isProtected) {
                failed(ChapterContentFailure.UNREADABLE)
            } else {
                epubSectionsText(opened)
            }
        } ?: failed(ChapterContentFailure.UNREADABLE)

    private fun epubSectionsText(book: EpubBook): ChapterContentResult<String> {
        val sections = book.sections
        val paragraphs = mutableListOf<String>()
        var totalBytes = 0L
        var failure: ChapterContentFailure? = null

        for (section in sections) {
            val chapterBytes = book.readBytes(section.path)

            failure =
                when {
                    chapterBytes == null -> {
                        ChapterContentFailure.UNREADABLE
                    }

                    totalBytes + chapterBytes.size > EPUB_TEXT_BUDGET_BYTES -> {
                        ChapterContentFailure.TOO_LARGE
                    }

                    else -> {
                        totalBytes += chapterBytes.size
                        paragraphs += htmlParagraphs(chapterBytes)
                        null
                    }
                }

            if (failure != null) break
        }

        val reason = failure

        return when {
            reason != null -> failed(reason)
            sections.isEmpty() -> failed(ChapterContentFailure.EMPTY)
            else -> paragraphsText(paragraphs = paragraphs)
        }
    }

    private fun paragraphsText(paragraphs: List<String>): ChapterContentResult<String> =
        if (paragraphs.isEmpty()) {
            failed(ChapterContentFailure.EMPTY)
        } else {
            ChapterContentResult.Ready(paragraphs.joinToString(separator = "\n\n"))
        }

    companion object {
        const val EPUB_TEXT_BUDGET_BYTES: Int = 16 * 1024 * 1024
        private const val DOWNLOADED_PREFIX = "downloaded:"
    }
}
