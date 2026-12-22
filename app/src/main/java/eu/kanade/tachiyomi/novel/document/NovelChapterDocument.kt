package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.novel.text.NovelBlock
import eu.kanade.tachiyomi.novel.text.NovelStyle
import eu.kanade.tachiyomi.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.novel.text.NovelTextBlock
import kotlinx.serialization.Serializable

// 8SIX -->

@Serializable
internal data class ChapterKey(
    val sourceId: Long,
    val novelPath: String,
    val chapterPath: String,
)

internal data class TextRange(
    val start: Int,
    val endExclusive: Int,
)

@Serializable
internal data class AnchorContext(
    val before: String,
    val after: String,
)

@Serializable
internal data class NovelLocation(
    val chapter: ChapterKey,
    val offset: Int,
    val revision: String? = null,
    val context: AnchorContext? = null,
)

internal enum class WritingMode { HORIZONTAL, VERTICAL_RL, VERTICAL_LR }

internal enum class TextDirection { AUTO, LTR, RTL }

internal enum class BidiMode { NORMAL, ISOLATE, OVERRIDE }

internal data class DocumentFlow(
    val language: String? = null,
    val direction: TextDirection = TextDirection.AUTO,
    val writingMode: WritingMode = WritingMode.HORIZONTAL,
    val bidi: BidiMode = BidiMode.NORMAL,
)

internal enum class StyleOrigin { NATIVE, AUTHOR }

internal data class StyleProperty(
    val kind: NovelStyle,
    val ratio: Float? = null,
    val origin: StyleOrigin = StyleOrigin.NATIVE,
)

internal data class BoxStyle(
    val width: Int? = null,
    val height: Int? = null,
    val background: Int? = null,
    val foreground: Int? = null,
)

internal data class ComputedStyle(
    val flow: DocumentFlow = DocumentFlow(),
    val box: BoxStyle = BoxStyle(),
    val text: List<StyleProperty> = emptyList(),
)

internal sealed interface LinkTarget {
    data class Anchor(
        val id: String,
    ) : LinkTarget

    data class External(
        val url: String,
    ) : LinkTarget
}

internal sealed interface InlinePayload {
    data class Link(
        val target: LinkTarget,
    ) : InlinePayload

    data class Image(
        val key: ResourceKey,
        val alt: String?,
    ) : InlinePayload

    data class Ruby(
        val annotation: String,
    ) : InlinePayload

    data class Font(
        val key: ResourceKey,
    ) : InlinePayload
}

internal data class InlineRun(
    val range: TextRange,
    val style: ComputedStyle,
    val payload: InlinePayload? = null,
)

internal data class ResourceKey(
    val chapter: ChapterKey,
    val identity: String,
)

internal enum class ResourceType { IMAGE, FONT }

internal data class ResourceDescriptor(
    val type: ResourceType,
    val size: BoxStyle,
)

/** The canonical text uses UTF-16 offsets. Adjacent blocks retain the reader's original newline separator. */
internal data class NovelChapterDocument(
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

    fun linkAt(offset: Int): LinkTarget? {
        val block = blocks.getOrNull(blockIndexAt(offset)) ?: return null
        val paragraph =
            when (block) {
                is NovelTextBlock -> block
                is NovelTableBlock ->
                    block.rows
                        .asSequence()
                        .flatten()
                        .map { it.block }
                        .firstOrNull { offset - block.start in it.start until it.end }
                else -> null
            } ?: return null
        val local = offset - block.start - if (block is NovelTableBlock) paragraph.start else 0
        return paragraph.spans.firstNotNullOfOrNull {
            if (local in it.start until it.end) (it.payload as? InlinePayload.Link)?.target else null
        }
    }

    fun linksIn(
        start: Int,
        end: Int,
    ): List<Pair<String, LinkTarget>> =
        buildList {
            fun append(
                paragraph: NovelTextBlock,
                offset: Int,
            ) {
                paragraph.spans.forEach { span ->
                    val target = (span.payload as? InlinePayload.Link)?.target ?: return@forEach
                    if (offset + span.start < end && offset + span.end > start) {
                        add(paragraph.text.substring(span.start, span.end) to target)
                    }
                }
            }
            val first = blockIndexAt(start).coerceAtLeast(0)
            for (index in first until blocks.size) {
                val block = blocks[index]
                if (block.start >= end) break
                when (block) {
                    is NovelTextBlock -> append(block, block.start)
                    is NovelTableBlock -> block.rows.forEach { row -> row.forEach { append(it.block, block.start + it.block.start) } }
                    else -> Unit
                }
            }
        }

    // Keep the vertical-rl layout while vertical-lr is still a horizontal fallback.
    val vertical: Boolean get() = flow.writingMode == WritingMode.VERTICAL_RL

    /** Index of the block at [offset], or the block before a separator. */
    fun blockIndexAt(offset: Int): Int {
        if (blocks.isEmpty()) return -1
        var low = 0
        var high = blocks.lastIndex
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (blocks[mid].start <= offset) low = mid else high = mid - 1
        }
        return low
    }

    fun location(offset: Int): NovelLocation {
        val safe = text.safeOffset(offset)
        return NovelLocation(key, safe, revision, text.anchorAt(safe))
    }

    fun resolve(location: NovelLocation): Int {
        if (location.chapter != key) return 0
        return when {
            location.revision == revision -> text.safeOffset(location.offset)
            location.revision == null -> offsets.fromLegacy(location.offset)
            else -> text.reanchor(location.context, location.offset)
        }
    }

    private val highlightText by lazy { TextProjection(text) }

    fun highlightRange(
        start: Int,
        end: Int,
        quote: String,
    ): TextRange? {
        if (end <= start || quote.isBlank()) return null
        val normalized = highlightText
        val expected = TextProjection(quote).text
        val original = normalized.indexOfBoundary(start)
        val mapped = normalized.indexOfBoundary(offsets.fromLegacy(start))

        fun matches(offset: Int) = offset >= 0 && normalized.text.startsWith(expected, offset)
        val candidate =
            when {
                matches(mapped) && matches(original) && mapped != original -> return null
                matches(original) -> original
                matches(mapped) -> mapped
                else -> normalized.text.uniqueIndexOf(expected) ?: return null
            }
        return TextRange(normalized.boundary(candidate), normalized.boundary(candidate + expected.length))
    }
}

/**
 * Maps the historical plain text to/from this parser's normalization. Preserve matching UTF-16 positions and use
 * nearby context where a separator or whitespace run changed. Keep an approximate position if the context is ambiguous.
 */
internal class NovelOffsetMap(
    private val legacy: String,
    private val current: String,
) {
    private val matchingStart by lazy {
        legacy.commonPrefixWith(current).length
    }

    private val matchingEnd by lazy {
        legacy.substring(matchingStart).commonSuffixWith(current.substring(matchingStart)).length
    }

    fun fromLegacy(offset: Int): Int = map(legacy, current, offset)

    fun toLegacy(offset: Int): Int = map(current, legacy, offset)

    private fun map(
        old: String,
        new: String,
        offset: Int,
    ): Int {
        val safe = old.safeOffset(offset)
        if (old == new || safe == 0 || safe < matchingStart) return new.safeOffset(safe)
        if (safe >= old.length - matchingEnd) return new.safeOffset(new.length - (old.length - safe))
        val approximate = (safe.toLong() * new.length / old.length).toInt()
        return new.reanchor(old.anchorAt(safe), approximate)
    }
}

/**
 * Compare saved excerpts after folding inseparable spaces. A run that used to collapse to one space keeps
 * both of its original bounds so the painted range still covers the full run.
 */
private class TextProjection(
    raw: String,
) {
    private val boundaries = IntArray(raw.length + 1)
    val text: String =
        buildString(raw.length) {
            raw.forEachIndexed { index, character ->
                val value =
                    when (character) {
                        '\u00a0', '\u2007', '\u202f', '\t' -> ' '
                        else -> character
                    }
                if (value != ' ' || lastOrNull() != ' ') {
                    boundaries[length] = index
                    append(value)
                }
            }
            boundaries[length] = raw.length
        }

    fun boundary(index: Int): Int = boundaries[index]

    fun indexOfBoundary(offset: Int): Int = boundaries.binarySearch(offset, toIndex = text.length + 1)
}

private const val CONTEXT_LENGTH = 24
private val INSEPARABLE_SPACES = Regex("[\\u00a0\\u2007\\u202f\\t]")

private fun String.comparableWhitespace() = replace(INSEPARABLE_SPACES, " ")

private fun String.safeOffset(offset: Int): Int {
    val bounded = offset.coerceIn(0, length)
    return if (bounded in 1 until length && this[bounded].isLowSurrogate() && this[bounded - 1].isHighSurrogate()) bounded - 1 else bounded
}

private fun String.anchorAt(offset: Int) =
    AnchorContext(
        substring(safeOffset(offset - CONTEXT_LENGTH), offset),
        substring(offset, safeOffset(offset + CONTEXT_LENGTH)),
    )

private fun String.reanchor(
    context: AnchorContext?,
    fallback: Int,
): Int {
    if (context == null) return safeOffset(fallback)
    val normalized = comparableWhitespace()
    val before = context.before.comparableWhitespace()
    val after = context.after.comparableWhitespace()
    val exact = normalized.uniqueIndexOf(before + after)?.plus(before.length)
    if (exact != null) return safeOffset(exact)
    val left = normalized.uniqueIndexOf(before)?.plus(before.length)
    val right = normalized.uniqueIndexOf(after)
    return safeOffset(if (left == null || right == null || left == right) left ?: right ?: fallback else fallback)
}

private fun String.uniqueIndexOf(needle: String): Int? {
    if (needle.isEmpty()) return null
    val first = indexOf(needle)
    return first.takeIf { it >= 0 && indexOf(needle, it + 1) < 0 }
}
// 8SIX <--
