package eu.kanade.tachiyomi.data.reader

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.CancellationException
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.ByteArrayInputStream

internal fun failed(reason: ChapterContentFailure): ChapterContentResult.Failed =
    ChapterContentResult.Failed(reason = reason)

internal fun readerChapter(chapterPath: String): SChapter = SChapter.create().apply { url = chapterPath }

internal fun decodePageBitmap(bytes: ByteArray): ChapterContentResult<ImageBitmap> {
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    return if (bitmap == null) {
        failed(ChapterContentFailure.UNREADABLE)
    } else {
        ChapterContentResult.Ready(bitmap.asImageBitmap())
    }
}

@Suppress("TooGenericExceptionCaught") // Extension code may throw any runtime exception on malformed pages.
internal suspend fun <T> callSource(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (exception: Exception) {
        Result.failure(exception)
    }

internal fun htmlParagraphs(bytes: ByteArray): List<String> =
    htmlParagraphs(Jsoup.parse(ByteArrayInputStream(bytes), null, ""))

internal fun htmlParagraphs(html: String): List<String> = htmlParagraphs(Jsoup.parse(html))

private fun htmlParagraphs(document: Document): List<String> {
    val blocks =
        document
            .body()
            .select(BLOCK_SELECTOR)
            .map { element -> element.text().trim() }
            .filter { it.isNotEmpty() }

    return blocks.ifEmpty { listOf(document.body().text().trim()).filter { it.isNotEmpty() } }
}

private const val BLOCK_SELECTOR = "h1, h2, h3, h4, h5, h6, p, li, blockquote, pre"
