package eu.kanade.tachiyomi.feature.reader.novel.state

import android.util.Log
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.document.ChapterKey
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.document.NovelOffsetMap
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.document.highlightRange
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

private const val TAG = "NovelReader"
private const val FILE_SCHEME = "file://"

/**
 * The chapter as the reader shows it: the HTML of [content] parsed into a document when there is HTML, else the flat
 * text. Images of [NovelChapterContent.localImages] load from their local copy. The document's offset map is rebuilt
 * against that flat text, because saved progress and highlights keep offsets into the flat text the reader showed
 * before it parsed chapters.
 */
@Suppress("TooGenericExceptionCaught") // Malformed markup may throw anything; the flat text still reads.
internal fun Chapter.toNovelText(
    content: NovelChapterContent,
    key: WorkKey,
): NovelChapterText {
    val sources = mutableMapOf<ResourceKey, String>()
    val document =
        content.html?.let { html ->
            try {
                NovelChapterParser.parse(
                    html = html,
                    baseUrl = content.baseUrl,
                    key = ChapterKey(sourceId = key.sourceId, novelPath = key.path, chapterPath = path),
                    localResources = content.localImages.keys,
                    registerResource = { resource, uri -> sources[resource] = content.localImages[uri] ?: uri },
                )
            } catch (error: Exception) {
                logWarning(message = "Showing the plain text of $path, its HTML did not parse", error = error)
                null
            }
        }

    return if (document == null || document.text.isBlank()) {
        toNovelText(content.text)
    } else {
        NovelChapterText(
            path = path,
            title = title,
            text = document.text,
            document = document.copy(offsets = NovelOffsetMap(legacy = content.text, current = document.text)),
            imageSources = sources.toMap(),
            imageSizes = imageSizes(document = document, sources = sources),
        )
    }
}

/**
 * The size of each image of [document]: read from the header of a local copy, else as its HTML declares it. Reads
 * files, so it runs with the parsing, off the main thread.
 */
internal fun imageSizes(
    document: NovelChapterDocument,
    sources: Map<ResourceKey, String>,
): Map<ResourceKey, NovelImageSize> =
    buildMap {
        sources.forEach { (key, source) ->
            val local = source.takeIf { uri -> uri.startsWith(FILE_SCHEME) }?.removePrefix(FILE_SCHEME)
            val box = document.resources[key]?.size
            val width = box?.width
            val height = box?.height
            val declared = if (width != null && height != null) NovelImageSize(width = width, height = height) else null

            (local?.let(NovelImageBounds::read) ?: declared)?.let { size -> put(key, size) }
        }
    }

/**
 * Loads [chapter] and parses its HTML on [dispatcher], off the main thread. [highlights] whose passage the parsed
 * chapter cannot find are logged.
 */
internal suspend fun ReaderContentLoader.novelChapterText(
    key: WorkKey,
    chapter: Chapter,
    dispatcher: CoroutineDispatcher,
    highlights: List<HighlightRecord>,
): ChapterContentResult<NovelChapterText> =
    when (val result = novelChapter(key = key, chapterPath = chapter.path)) {
        is ChapterContentResult.Failed -> {
            result
        }

        is ChapterContentResult.Ready -> {
            val shown = withContext(dispatcher) { chapter.toNovelText(content = result.content, key = key) }

            logUnmatchedHighlights(chapter = shown, highlights = highlights)
            ChapterContentResult.Ready(shown)
        }
    }

/** The offset that progress stores for [offset] of the shown text: an offset into the flat text. */
internal fun NovelChapterText.storedOffset(offset: Long): Long =
    document?.run { offsets.toLegacy(offset.toSafeInt()).toLong() } ?: offset

/** [storedOffset] of the loaded chapter at [chapterPath]; an offset of a chapter not loaded is kept. */
internal fun List<NovelChapterText>.storedOffset(
    chapterPath: String,
    offset: Long,
): Long = firstOrNull { chapter -> chapter.path == chapterPath }?.storedOffset(offset) ?: offset

/** The offset of the shown text for an offset [stored] into the flat text. */
internal fun NovelChapterText.shownOffset(stored: Long): Long =
    document?.run { offsets.fromLegacy(stored.toSafeInt()).toLong() } ?: stored

/**
 * [record] moved from the flat text onto the shown text by its quoted passage. A passage the document cannot find
 * stays at its offsets carried over by the offset map; the stored highlight is never changed.
 */
internal fun HighlightRecord.shownIn(document: NovelChapterDocument?): HighlightRecord {
    val range = document?.highlightRange(start = start, end = end, quote = text)

    return when {
        document == null -> this
        range != null -> copy(start = range.start, end = range.endExclusive)
        else -> copy(start = document.offsets.fromLegacy(start), end = document.offsets.fromLegacy(end))
    }
}

/** Logs the highlights of [chapter] whose passage its document cannot find, which then keep their offsets. */
internal fun logUnmatchedHighlights(
    chapter: NovelChapterText,
    highlights: List<HighlightRecord>,
) {
    val document = chapter.document ?: return
    val unmatched =
        highlights.count { record ->
            record.chapterPath == chapter.path &&
                document.highlightRange(start = record.start, end = record.end, quote = record.text) == null
        }

    if (unmatched > 0) logWarning(message = "$unmatched highlights of ${chapter.path} kept their offsets")
}

private fun Long.toSafeInt(): Int = coerceIn(minimumValue = 0L, maximumValue = Int.MAX_VALUE.toLong()).toInt()

// Plain JVM tests have no android.util.Log; a missing log line never stops reading.
private fun logWarning(
    message: String,
    error: Throwable? = null,
) {
    @Suppress("SwallowedException", "TooGenericExceptionCaught")
    try {
        Log.w(TAG, message, error)
    } catch (_: RuntimeException) {
        // Not mocked in plain JVM tests.
    }
}
