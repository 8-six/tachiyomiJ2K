package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.nodes.Document

internal fun failed(reason: ChapterContentFailure): ChapterContentResult.Failed =
    ChapterContentResult.Failed(reason = reason)

/** A chapter of the local source, which needs only its path. */
internal fun readerChapter(chapterPath: String): SChapter = SChapter.create().apply { url = chapterPath }

@Suppress("TooGenericExceptionCaught") // Extension code may throw any runtime exception on malformed pages.
internal suspend fun <T> callSource(block: suspend () -> T): Result<T> =
    try {
        Result.success(extensionCall { block() })
    } catch (error: CancellationException) {
        throw error
    } catch (exception: Exception) {
        Result.failure(exception)
    }

/** The flat text of a chapter, or null when it has nothing to show. */
internal fun chapterText(document: Document): String? =
    chapterText(paragraphs = htmlParagraphs(document), hasPicture = hasPicture(document))

// A chapter with only pictures, such as a cover or a map, has no flat text: one character stands for it, as an image
// does in the parsed chapter.
internal fun chapterText(
    paragraphs: List<String>,
    hasPicture: Boolean,
): String? =
    when {
        paragraphs.isNotEmpty() -> paragraphs.joinToString(separator = "\n\n")
        hasPicture -> NovelImageBlock.OBJECT.toString()
        else -> null
    }

internal fun hasPicture(document: Document): Boolean =
    document.select("img").any { image -> NovelLocalImages.sourceOf(image) != null }

internal fun htmlParagraphs(document: Document): List<String> {
    val blocks =
        document
            .body()
            .select(BLOCK_SELECTOR)
            .map { element -> element.text().trim() }
            .filter { it.isNotEmpty() }

    return blocks.ifEmpty { listOf(document.body().text().trim()).filter { it.isNotEmpty() } }
}

private const val BLOCK_SELECTOR = "h1, h2, h3, h4, h5, h6, p, li, blockquote, pre"

/**
 * The web address relative links and images of a chapter resolve against: the source's chapter URL, else the chapter
 * path on the source's base URL. Null when the source has no web address, so relative images are left out.
 */
internal fun chapterBaseUrl(
    source: Any,
    chapter: SChapter,
): String? {
    val absolute = chapter.url.toHttpUrlOrNull()?.toString()
    val http = source as? HttpSource
    val sourceUrl =
        http?.let { site ->
            runCatching { site.getChapterUrl(chapter) }
                .getOrNull()
                ?.takeIf { url -> url.toHttpUrlOrNull() != null }
                ?: site.baseUrl
                    .toHttpUrlOrNull()
                    ?.resolve(chapter.url)
                    ?.toString()
        }

    return absolute ?: sourceUrl
}
