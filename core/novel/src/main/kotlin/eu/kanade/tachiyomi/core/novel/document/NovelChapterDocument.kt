package eu.kanade.tachiyomi.core.novel.document

import eu.kanade.tachiyomi.core.novel.text.NovelBlock
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.core.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.core.novel.text.NovelSpan
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTextBlock

/** The canonical text uses UTF-16 offsets. Adjacent blocks retain the reader's original newline separator. */
data class NovelChapterDocument(
    val key: ChapterKey,
    val revision: String,
    val text: String,
    val blocks: List<NovelBlock>,
    val anchors: Map<String, Int> = emptyMap(),
    val resources: Map<ResourceKey, ResourceDescriptor> = emptyMap(),
    val flow: DocumentFlow = DocumentFlow(),
    val offsets: NovelOffsetMap = NovelOffsetMap(text, text),
    val footnotes: Map<String, String> = emptyMap(),
) {
    val length: Int get() = text.length

    // Keep the vertical-rl layout while vertical-lr is still a horizontal fallback.
    val isVertical: Boolean get() = flow.writingMode == WritingMode.VERTICAL_RL

    internal val highlightText by lazy { TextProjection(text) }
}

fun NovelChapterDocument.linkAt(offset: Int): LinkTarget? {
    val block = blocks.getOrNull(blockIndexAt(offset)) ?: return null
    val blockOffset = offset - block.start

    return paragraphAt(block, blockOffset)?.let { paragraph ->
        val local = blockOffset - if (block is NovelTableBlock) paragraph.start else 0

        paragraph.spans.firstNotNullOfOrNull { span ->
            if (local in span.start until span.end) span.linkTarget() else null
        }
    }
}

fun NovelChapterDocument.linksIn(
    start: Int,
    end: Int,
): List<Pair<String, LinkTarget>> =
    blocks
        .asSequence()
        .drop(blockIndexAt(start).coerceAtLeast(0))
        .takeWhile { it.start < end }
        .flatMap(::paragraphsWithOffsets)
        .flatMap { (paragraph, offset) -> paragraph.linksOverlapping(offset = offset, start = start, end = end) }
        .toList()

/** Index of the block at [offset], or the block before a separator. */
fun NovelChapterDocument.blockIndexAt(offset: Int): Int {
    if (blocks.isEmpty()) return -1
    var low = 0
    var high = blocks.lastIndex

    while (low < high) {
        val mid = low + high + 1 ushr 1

        if (blocks[mid].start <= offset) low = mid else high = mid - 1
    }

    return low
}

fun NovelChapterDocument.location(offset: Int): NovelLocation {
    val safe = text.safeOffset(offset)

    return NovelLocation(chapter = key, offset = safe, revision = revision, context = text.anchorAt(safe))
}

fun NovelChapterDocument.resolve(location: NovelLocation): Int {
    if (location.chapter != key) return 0

    return when {
        location.revision == revision -> text.safeOffset(location.offset)
        location.revision == null -> offsets.fromLegacy(location.offset)
        else -> text.reanchor(location.context, location.offset)
    }
}

fun NovelChapterDocument.highlightRange(
    start: Int,
    end: Int,
    quote: String,
): TextRange? {
    if (end <= start || quote.isBlank()) return null
    val normalized = highlightText
    val expected = TextProjection(quote).text
    val candidate =
        normalized.quoteStart(
            expected = expected,
            original = normalized.indexOfBoundary(start),
            mapped = normalized.indexOfBoundary(offsets.fromLegacy(start)),
        )

    return candidate?.let { index ->
        TextRange(
            start = normalized.boundary(index),
            endExclusive = normalized.boundary(index + expected.length),
        )
    }
}

// A quote found at both the original and the remapped offset is ambiguous, so it is not highlighted.
private fun TextProjection.quoteStart(
    expected: String,
    original: Int,
    mapped: Int,
): Int? {
    fun matches(offset: Int) = offset >= 0 && text.startsWith(expected, offset)

    return when {
        matches(mapped) && matches(original) && mapped != original -> null
        matches(original) -> original
        matches(mapped) -> mapped
        else -> text.uniqueIndexOf(expected)
    }
}

private fun paragraphAt(
    block: NovelBlock,
    blockOffset: Int,
): NovelTextBlock? =
    when (block) {
        is NovelTextBlock -> {
            block
        }

        is NovelTableBlock -> {
            block.rows
                .asSequence()
                .flatten()
                .map { it.block }
                .firstOrNull { blockOffset in it.start until it.end }
        }

        is NovelImageBlock, is NovelRuleBlock -> {
            null
        }
    }

private fun paragraphsWithOffsets(block: NovelBlock): Sequence<Pair<NovelTextBlock, Int>> =
    when (block) {
        is NovelTextBlock -> {
            sequenceOf(block to block.start)
        }

        is NovelTableBlock -> {
            block.rows
                .asSequence()
                .flatten()
                .map { it.block to block.start + it.block.start }
        }

        is NovelImageBlock, is NovelRuleBlock -> {
            emptySequence()
        }
    }

private fun NovelTextBlock.linksOverlapping(
    offset: Int,
    start: Int,
    end: Int,
): List<Pair<String, LinkTarget>> =
    spans.mapNotNull { span ->
        val target = span.linkTarget()

        if (target != null && offset + span.start < end && offset + span.end > start) {
            text.substring(startIndex = span.start, endIndex = span.end) to target
        } else {
            null
        }
    }

private fun NovelSpan.linkTarget(): LinkTarget? = (payload as? InlinePayload.Link)?.target
