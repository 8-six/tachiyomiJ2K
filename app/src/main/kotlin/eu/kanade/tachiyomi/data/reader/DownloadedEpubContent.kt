package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.source.local.EpubBook

/**
 * A chapter downloaded as an EPUB: its sections joined into one HTML page, each in a section element, so the reader
 * keeps their formatting, with the images they take copied out of the book by [images] so they show offline. The book
 * is opened once and stays open while its sections are read and its images copied. Sections past [budgetBytes] fail
 * the chapter as too large.
 */
internal class DownloadedEpubContent(
    private val images: NovelLocalImages,
    private val budgetBytes: Int,
) {
    fun read(
        bytes: ByteArray,
        chapterId: String,
    ): ChapterContentResult<NovelChapterContent> =
        EpubBook.open(bytes)?.use { opened ->
            if (opened.isProtected) {
                failed(ChapterContentFailure.UNREADABLE)
            } else {
                joinedSections(book = opened, chapterId = chapterId)
            }
        } ?: failed(ChapterContentFailure.UNREADABLE)

    // Image sources are rewritten from the book's root first, as sections may sit in different folders.
    private fun joinedSections(
        book: EpubBook,
        chapterId: String,
    ): ChapterContentResult<NovelChapterContent> {
        val paragraphs = mutableListOf<String>()
        val html = StringBuilder(HTML_START)
        var totalBytes = 0L
        var hasPicture = false
        var failure: ChapterContentFailure? = null

        for (section in book.sections) {
            val sectionBytes = book.readBytes(section.path)

            failure =
                when {
                    sectionBytes == null -> {
                        ChapterContentFailure.UNREADABLE
                    }

                    totalBytes + sectionBytes.size > budgetBytes -> {
                        ChapterContentFailure.TOO_LARGE
                    }

                    else -> {
                        val document = NovelLocalImages.epubPage(sectionBytes)

                        totalBytes += sectionBytes.size
                        paragraphs += htmlParagraphs(document)
                        hasPicture = hasPicture || hasPicture(document)
                        NovelLocalImages.rootImageSources(document = document, documentPath = section.path)
                        html.append("<section>").append(document.body().html()).append("</section>")
                        null
                    }
                }

            if (failure != null) break
        }

        val text = chapterText(paragraphs = paragraphs, hasPicture = hasPicture)

        return if (failure != null || text == null) {
            failed(failure ?: ChapterContentFailure.EMPTY)
        } else {
            chapter(book = book, text = text, html = html, id = chapterId)
        }
    }

    private fun chapter(
        book: EpubBook,
        text: String,
        html: StringBuilder,
        id: String,
    ): ChapterContentResult<NovelChapterContent> {
        val markup = html.append(HTML_END).toString()
        val localImages =
            images.resolve(
                html = markup,
                chapterId = id,
                documentPath = "",
                read = { path -> book.readBytes(path = path, limit = NovelLocalImages.MAX_IMAGE_BYTES) },
            )

        return ChapterContentResult.Ready(NovelChapterContent(text = text, html = markup, localImages = localImages))
    }

    private companion object {
        const val HTML_START = "<html><head></head><body>"
        const val HTML_END = "</body></html>"
    }
}
