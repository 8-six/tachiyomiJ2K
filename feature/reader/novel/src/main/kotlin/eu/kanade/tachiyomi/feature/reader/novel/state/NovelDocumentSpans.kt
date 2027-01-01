package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.core.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.core.novel.text.NovelSpan
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTextBlock

/**
 * The inline spans of every paragraph and table cell of the document, moved to offsets into the chapter text, so the
 * reader can draw them over the one text it lays out without changing any offset.
 */
fun NovelChapterDocument.chapterSpans(): List<NovelSpan> =
    blocks.flatMap { block ->
        when (block) {
            is NovelTextBlock -> {
                block.spans.map { span -> span.shiftedBy(block.start) }
            }

            is NovelTableBlock -> {
                block.rows.flatten().flatMap { cell ->
                    cell.block.spans.map { span -> span.shiftedBy(block.start + cell.block.start) }
                }
            }

            is NovelImageBlock, is NovelRuleBlock -> {
                emptyList()
            }
        }
    }

/** The images that stand for one object character of the chapter text, by their offset. */
fun NovelChapterDocument.imagesByOffset(): Map<Int, NovelImageBlock> =
    blocks
        .filterIsInstance<NovelImageBlock>()
        .filter { image -> text.getOrNull(image.start) == NovelImageBlock.OBJECT }
        .associateBy { image -> image.start }

/** The offsets of the horizontal rules, each standing for one object character of the chapter text. */
internal fun NovelChapterDocument.ruleOffsets(): List<Int> =
    blocks
        .asSequence()
        .filterIsInstance<NovelRuleBlock>()
        .map { rule -> rule.start }
        .filter { offset -> offset in text.indices }
        .toList()

/** The image under a tap at [offset]; a tap on the right half of a placeholder reports the offset after it. */
fun NovelChapterDocument.imageAt(offset: Int): NovelImageBlock? {
    val images = imagesByOffset()

    return images[offset] ?: images[offset - 1]
}

private fun NovelSpan.shiftedBy(offset: Int): NovelSpan = copy(start = start + offset, end = end + offset)
